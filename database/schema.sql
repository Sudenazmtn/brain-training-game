-- Beyin Antrenmanı · online veritabanı (Supabase / PostgreSQL)
-- Bu dosya Supabase projesine uygulanan migration'ların sırasıyla birebir kopyasıdır.
-- Yeni bir Supabase projesinde SQL Editor'e yapıştırılıp çalıştırılırsa aynı veritabanı kurulur.

-- ======================================================================
-- 20261219152432 · create_players_and_plays
-- ======================================================================
-- Beyin Antrenmanı: oyuncular, oturumlar ve oynanan seviyeler.
-- Tablolar API'ye açık olmayan "private" şemasında durur; oyun yalnızca
-- public şemadaki fonksiyonları (RPC) çağırabilir.

create extension if not exists pgcrypto with schema extensions;

create schema if not exists private;
revoke all on schema private from public, anon, authenticated;

create table private.players (
  id              uuid primary key default gen_random_uuid(),
  name            text not null check (char_length(name) between 2 and 20),
  name_key        text not null unique,               -- küçük harfli ad: "Sude" ile "sude" aynı kişi
  pin_hash        text not null,                      -- PIN açık metin değil, bcrypt ile şifrelenmiş
  color           text not null default '#185FA5' check (color ~ '^#[0-9A-Fa-f]{6}$'),
  failed_logins   int  not null default 0,
  locked_until    timestamptz,
  created_at      timestamptz not null default now()
);

create table private.sessions (
  token       uuid primary key default gen_random_uuid(),
  player_id   uuid not null references private.players(id) on delete cascade,
  created_at  timestamptz not null default now()
);

create table private.plays (
  id           bigint generated always as identity primary key,
  player_id    uuid not null references private.players(id) on delete cascade,
  game_id      text not null check (char_length(game_id) between 1 and 60),
  level        int  not null check (level between 1 and 100),
  score        int  not null check (score between 0 and 1000000),
  score_text   text check (char_length(score_text) <= 80),
  stars        smallint not null check (stars between 0 and 3),
  duration_ms  int  not null check (duration_ms between 0 and 86400000),
  played_at    timestamptz not null default now()
);

create index plays_player_game_idx on private.plays (player_id, game_id, level);
create index plays_game_idx on private.plays (game_id);
create index sessions_player_idx on private.sessions (player_id);

alter table private.players enable row level security;
alter table private.sessions enable row level security;
alter table private.plays enable row level security;

-- ======================================================================
-- 20261219152459 · create_game_api_functions
-- ======================================================================
-- Oyunun çağırdığı fonksiyonlar. Hepsi "security definer": tabloya oyun değil,
-- bu fonksiyonlar erişir; böylece kimse başkasının adına skor yazamaz.

-- Oturum anahtarından oyuncuyu bulur; geçersizse hata verir.
create or replace function private.player_for(p_token uuid)
returns uuid
language plpgsql stable security definer set search_path = ''
as $$
declare v_id uuid;
begin
  select player_id into v_id from private.sessions where token = p_token;
  if v_id is null then
    raise exception 'Oturum süresi doldu, lütfen yeniden giriş yap.';
  end if;
  return v_id;
end $$;

-- Oyuncu bilgisini ve yeni bir oturum anahtarını JSON olarak döndürür.
create or replace function private.open_session(p_player uuid)
returns json
language plpgsql security definer set search_path = ''
as $$
declare v_token uuid; v_row private.players;
begin
  insert into private.sessions (player_id) values (p_player) returning token into v_token;
  select * into v_row from private.players where id = p_player;
  return json_build_object('token', v_token, 'id', v_row.id, 'name', v_row.name, 'color', v_row.color);
end $$;

-- Yeni profil: ad 2-20 karakter, PIN 4 rakam.
create or replace function public.register_player(p_name text, p_pin text, p_color text default '#185FA5')
returns json
language plpgsql security definer set search_path = ''
as $$
declare v_name text := btrim(p_name); v_id uuid;
begin
  if v_name is null or char_length(v_name) not between 2 and 20 then
    raise exception 'Ad 2 ile 20 karakter arasında olmalı.';
  end if;
  if p_pin is null or p_pin !~ '^[0-9]{4}$' then
    raise exception 'PIN 4 rakamdan oluşmalı.';
  end if;
  if exists (select 1 from private.players where name_key = lower(v_name)) then
    raise exception 'Bu ad alınmış, başka bir ad dene.';
  end if;
  insert into private.players (name, name_key, pin_hash, color)
  values (v_name, lower(v_name), extensions.crypt(p_pin, extensions.gen_salt('bf')),
          coalesce(nullif(p_color, ''), '#185FA5'))
  returning id into v_id;
  return private.open_session(v_id);
end $$;

-- Giriş: 5 yanlış denemeden sonra profil 5 dakika kilitlenir (PIN tahminini zorlaştırır).
create or replace function public.login_player(p_name text, p_pin text)
returns json
language plpgsql security definer set search_path = ''
as $$
declare v_row private.players;
begin
  select * into v_row from private.players where name_key = lower(btrim(p_name));
  if v_row.id is null then
    raise exception 'Ad ya da PIN yanlış.';
  end if;
  if v_row.locked_until is not null and v_row.locked_until > now() then
    raise exception 'Çok fazla yanlış deneme. Birkaç dakika sonra tekrar dene.';
  end if;
  if v_row.pin_hash <> extensions.crypt(coalesce(p_pin, ''), v_row.pin_hash) then
    update private.players
       set failed_logins = failed_logins + 1,
           locked_until  = case when failed_logins + 1 >= 5 then now() + interval '5 minutes' end
     where id = v_row.id;
    raise exception 'Ad ya da PIN yanlış.';
  end if;
  update private.players set failed_logins = 0, locked_until = null where id = v_row.id;
  return private.open_session(v_row.id);
end $$;

create or replace function public.logout_player(p_token uuid)
returns void
language sql security definer set search_path = ''
as $$ delete from private.sessions where token = p_token; $$;

-- Bir seviyenin sonucunu kaydeder.
create or replace function public.record_play(p_token uuid, p_game text, p_level int, p_score int,
                                              p_score_text text, p_stars int, p_duration_ms int)
returns void
language plpgsql security definer set search_path = ''
as $$
begin
  insert into private.plays (player_id, game_id, level, score, score_text, stars, duration_ms)
  values (private.player_for(p_token), p_game, p_level, greatest(p_score, 0),
          left(p_score_text, 80), p_stars, greatest(p_duration_ms, 0));
end $$;

-- Oyuncunun her seviyedeki en iyi yıldızı (seviye haritası ve kilitler için).
create or replace function public.get_progress(p_token uuid)
returns table (game_id text, level int, stars int)
language sql stable security definer set search_path = ''
as $$
  select p.game_id, p.level, max(p.stars)::int
    from private.plays p
   where p.player_id = private.player_for(p_token)
   group by p.game_id, p.level;
$$;

-- Oyun başına özet: kaç kez oynandı, toplam süre, toplam yıldız, en yüksek geçilen seviye.
create or replace function public.get_player_stats(p_token uuid)
returns table (game_id text, plays int, total_ms bigint, stars int, best_level int, last_played timestamptz)
language sql stable security definer set search_path = ''
as $$
  with mine as (
    select * from private.plays where player_id = private.player_for(p_token)
  ), best as (
    select game_id, level, max(stars) as stars from mine group by game_id, level
  )
  select m.game_id, count(*)::int, sum(m.duration_ms)::bigint,
         (select coalesce(sum(b.stars), 0)::int from best b where b.game_id = m.game_id),
         (select coalesce(max(b.level) filter (where b.stars > 0), 0)::int from best b where b.game_id = m.game_id),
         max(m.played_at)
    from mine m
   group by m.game_id;
$$;

-- Oyuncunun son oynayışları (en yeni önce).
create or replace function public.get_recent_plays(p_token uuid, p_limit int default 20)
returns table (game_id text, level int, score int, score_text text, stars int, duration_ms int, played_at timestamptz)
language sql stable security definer set search_path = ''
as $$
  select game_id, level, score, score_text, stars::int, duration_ms, played_at
    from private.plays
   where player_id = private.player_for(p_token)
   order by played_at desc
   limit least(greatest(p_limit, 1), 100);
$$;

-- Sıralama: her seviyedeki en iyi yıldızların toplamı; eşitlikte en yüksek seviye, sonra daha az süre.
-- p_game boşsa bütün oyunların toplamı.
create or replace function public.get_leaderboard(p_game text default null, p_limit int default 20)
returns table (rank int, name text, color text, stars int, best_level int, total_ms bigint)
language sql stable security definer set search_path = ''
as $$
  with best as (
    select player_id, game_id, level, max(stars) as stars, min(duration_ms) filter (where stars > 0) as ms
      from private.plays
     where p_game is null or game_id = p_game
     group by player_id, game_id, level
  ), totals as (
    select player_id, sum(stars)::int as stars,
           coalesce(max(level) filter (where stars > 0), 0)::int as best_level,
           coalesce(sum(ms), 0)::bigint as total_ms
      from best group by player_id
  )
  select (row_number() over (order by t.stars desc, t.best_level desc, t.total_ms asc))::int,
         pl.name, pl.color, t.stars, t.best_level, t.total_ms
    from totals t join private.players pl on pl.id = t.player_id
   where t.stars > 0
   order by 1
   limit least(greatest(p_limit, 1), 100);
$$;

-- Yalnızca bu fonksiyonlar dışarıya açık.
revoke all on function private.player_for(uuid) from public, anon, authenticated;
revoke all on function private.open_session(uuid) from public, anon, authenticated;
grant execute on function public.register_player(text, text, text) to anon, authenticated;
grant execute on function public.login_player(text, text) to anon, authenticated;
grant execute on function public.logout_player(uuid) to anon, authenticated;
grant execute on function public.record_play(uuid, text, int, int, text, int, int) to anon, authenticated;
grant execute on function public.get_progress(uuid) to anon, authenticated;
grant execute on function public.get_player_stats(uuid) to anon, authenticated;
grant execute on function public.get_recent_plays(uuid, int) to anon, authenticated;
grant execute on function public.get_leaderboard(text, int) to anon, authenticated;

-- ======================================================================
-- 20261219210904 · password_instead_of_pin_and_clear_errors
-- ======================================================================
-- PIN yerine şifre ve daha açık hata mesajları.
-- Eski (PIN'li) fonksiyonlar kaldırılır; mevcut profiller eski PIN'lerini şifre olarak kullanmaya devam eder.

drop function if exists public.register_player(text, text, text);
drop function if exists public.login_player(text, text);

alter table private.players rename column pin_hash to password_hash;

-- Yeni profil: ad 2-20 karakter, şifre 6-64 karakter.
create function public.register_player(p_name text, p_password text, p_color text default '#185FA5')
returns json
language plpgsql security definer set search_path = ''
as $$
declare v_name text := btrim(p_name); v_id uuid;
begin
  if v_name is null or v_name = '' then
    raise exception 'Bir ad yazmalısın.';
  end if;
  if char_length(v_name) not between 2 and 20 then
    raise exception 'Ad 2 ile 20 karakter arasında olmalı.';
  end if;
  if p_password is null or char_length(p_password) < 6 then
    raise exception 'Şifre en az 6 karakter olmalı.';
  end if;
  if char_length(p_password) > 64 then
    raise exception 'Şifre en fazla 64 karakter olabilir.';
  end if;
  if exists (select 1 from private.players where name_key = lower(v_name)) then
    raise exception 'Bu ad başka bir oyuncu tarafından alınmış. Başka bir ad dene.';
  end if;
  insert into private.players (name, name_key, password_hash, color)
  values (v_name, lower(v_name), extensions.crypt(p_password, extensions.gen_salt('bf')),
          coalesce(nullif(p_color, ''), '#185FA5'))
  returning id into v_id;
  return private.open_session(v_id);
end $$;

-- Giriş. Hata mesajları ne olduğunu açıkça söyler:
-- profil yoksa "profil yok", şifre yanlışsa kalan deneme hakkı, 5 yanlıştan sonra 5 dakika kilit.
create function public.login_player(p_name text, p_password text)
returns json
language plpgsql security definer set search_path = ''
as $$
declare v_row private.players; v_left int;
begin
  if p_name is null or btrim(p_name) = '' then
    raise exception 'Adını yazmalısın.';
  end if;
  if p_password is null or p_password = '' then
    raise exception 'Şifreni yazmalısın.';
  end if;
  select * into v_row from private.players where name_key = lower(btrim(p_name));
  if v_row.id is null then
    raise exception 'Bu adla kayıtlı bir profil yok. Önce "Yeni profil" ile kayıt ol.';
  end if;
  if v_row.locked_until is not null and v_row.locked_until > now() then
    raise exception 'Çok fazla yanlış deneme yapıldı. % dakika sonra tekrar dene.',
      greatest(1, ceil(extract(epoch from v_row.locked_until - now()) / 60)::int);
  end if;
  if v_row.password_hash <> extensions.crypt(p_password, v_row.password_hash) then
    v_left := 4 - v_row.failed_logins;
    update private.players
       set failed_logins = case when failed_logins + 1 >= 5 then 0 else failed_logins + 1 end,
           locked_until  = case when failed_logins + 1 >= 5 then now() + interval '5 minutes' end
     where id = v_row.id;
    if v_left <= 0 then
      raise exception 'Şifre yanlış. Çok fazla deneme yapıldığı için profil 5 dakika kilitlendi.';
    end if;
    raise exception 'Şifre yanlış. % deneme hakkın kaldı.', v_left;
  end if;
  update private.players set failed_logins = 0, locked_until = null where id = v_row.id;
  return private.open_session(v_row.id);
end $$;

grant execute on function public.register_player(text, text, text) to anon, authenticated;
grant execute on function public.login_player(text, text) to anon, authenticated;

-- ======================================================================
-- 20261219210924 · fix_login_attempt_counter
-- ======================================================================
-- Düzeltme: hata fırlatmak (raise exception) yapılan her değişikliği geri alır; bu yüzden
-- yanlış şifre sayacı hiç artmıyordu ve kilit çalışmıyordu. Yanlış şifrede artık hata
-- fırlatılmaz, {"error": "..."} döndürülür; böylece sayaç kaydedilir.
create or replace function public.login_player(p_name text, p_password text)
returns json
language plpgsql security definer set search_path = ''
as $$
declare v_row private.players; v_left int;
begin
  if p_name is null or btrim(p_name) = '' then
    raise exception 'Adını yazmalısın.';
  end if;
  if p_password is null or p_password = '' then
    raise exception 'Şifreni yazmalısın.';
  end if;
  select * into v_row from private.players where name_key = lower(btrim(p_name));
  if v_row.id is null then
    raise exception 'Bu adla kayıtlı bir profil yok. Önce "Yeni profil" ile kayıt ol.';
  end if;
  if v_row.locked_until is not null and v_row.locked_until > now() then
    raise exception 'Çok fazla yanlış deneme yapıldı. % dakika sonra tekrar dene.',
      greatest(1, ceil(extract(epoch from v_row.locked_until - now()) / 60)::int);
  end if;
  if v_row.password_hash <> extensions.crypt(p_password, v_row.password_hash) then
    v_left := 4 - v_row.failed_logins;
    update private.players
       set failed_logins = case when v_left <= 0 then 0 else failed_logins + 1 end,
           locked_until  = case when v_left <= 0 then now() + interval '5 minutes' end
     where id = v_row.id;
    if v_left <= 0 then
      return json_build_object('error', 'Şifre yanlış. Çok fazla deneme yapıldığı için profil 5 dakika kilitlendi.');
    end if;
    return json_build_object('error', format('Şifre yanlış. %s deneme hakkın kaldı.', v_left));
  end if;
  update private.players set failed_logins = 0, locked_until = null where id = v_row.id;
  return private.open_session(v_row.id);
end $$;
