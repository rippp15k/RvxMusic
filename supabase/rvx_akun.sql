-- RvxMusic: profil, data akun, dan foto profil. Aman dijalankan berulang.
create table if not exists public.profiles (
  id uuid primary key default auth.uid() references auth.users(id) on delete cascade,
  display_name text not null default '' check (char_length(display_name) <= 50),
  username text unique check (username ~ '^[a-z0-9_.]{3,20}$'),
  avatar_url text,
  updated_at timestamptz not null default now()
);
create table if not exists public.user_data (
  id uuid primary key default auth.uid() references auth.users(id) on delete cascade,
  data jsonb not null default '{}'::jsonb check (pg_column_size(data) < 2000000),
  updated_at timestamptz not null default now()
);
alter table public.profiles enable row level security;
alter table public.user_data enable row level security;

drop policy if exists "profil sendiri" on public.profiles;
create policy "profil sendiri" on public.profiles for all to authenticated
  using (id = auth.uid()) with check (id = auth.uid());
drop policy if exists "data sendiri" on public.user_data;
create policy "data sendiri" on public.user_data for all to authenticated
  using (id = auth.uid()) with check (id = auth.uid());
grant select, insert, update, delete on public.profiles, public.user_data to authenticated;

-- Foto profil: siapa saja boleh melihat, hanya pemilik yang boleh mengisi foldernya.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('avatars', 'avatars', true, 1048576, array['image/jpeg'])
on conflict (id) do nothing;
drop policy if exists "avatar sendiri" on storage.objects;
create policy "avatar sendiri" on storage.objects for all to authenticated
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = auth.uid()::text)
  with check (bucket_id = 'avatars' and (storage.foldername(name))[1] = auth.uid()::text);

-- Sinkron real-time: versi baris supaya dua HP tidak saling menimpa.
alter table public.user_data add column if not exists version bigint not null default 0;

-- Playlist per akun. Yang dihapus ditandai "deleted" supaya HP lain ikut menghapus.
create table if not exists public.rvx_playlists (
  user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  name text not null check (char_length(name) <= 300),
  tracks jsonb not null default '[]'::jsonb check (pg_column_size(tracks) < 2000000),
  deleted boolean not null default false,
  version bigint not null default 1,
  updated_at timestamptz not null default now(),
  primary key (user_id, name)
);
alter table public.rvx_playlists enable row level security;
drop policy if exists "playlist sendiri" on public.rvx_playlists;
create policy "playlist sendiri" on public.rvx_playlists for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
grant select, insert, update, delete on public.rvx_playlists to authenticated;

-- Simpan hanya kalau belum diubah HP lain sejak dibaca (false = baca ulang dulu).
create or replace function public.rvx_save_data(p_data jsonb, p_version bigint)
returns boolean language plpgsql security invoker set search_path = public as $$
begin
  insert into public.user_data as u (id, data, version) values (auth.uid(), p_data, 1)
  on conflict (id) do update set data = excluded.data, version = u.version + 1, updated_at = now()
  where u.version = p_version;
  return found;
end $$;

create or replace function public.rvx_save_playlist(p_name text, p_tracks jsonb, p_deleted boolean, p_version bigint)
returns boolean language plpgsql security invoker set search_path = public as $$
begin
  insert into public.rvx_playlists as p (user_id, name, tracks, deleted) values (auth.uid(), p_name, p_tracks, p_deleted)
  on conflict (user_id, name) do update set tracks = excluded.tracks, deleted = excluded.deleted, version = p.version + 1, updated_at = now()
  where p.version = p_version;
  return found;
end $$;
grant execute on function public.rvx_save_data(jsonb, bigint), public.rvx_save_playlist(text, jsonb, boolean, bigint) to authenticated;

-- Kabari HP lain begitu ada perubahan.
do $$
declare t text;
begin
  foreach t in array array['user_data', 'rvx_playlists'] loop
    if not exists (select 1 from pg_publication_tables where pubname = 'supabase_realtime' and schemaname = 'public' and tablename = t) then
      execute format('alter publication supabase_realtime add table public.%I', t);
    end if;
  end loop;
end $$;
