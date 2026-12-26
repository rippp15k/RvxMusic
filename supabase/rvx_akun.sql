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
