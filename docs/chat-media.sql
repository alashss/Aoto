-- Penyimpanan foto, video, dan voice note untuk chat teman (DM).
-- Jalankan SEKALI di Supabase: SQL Editor -> tempel -> Run.
-- Aplikasi mengunggah ke bucket publik "chat-media" dengan jalur "<id-user>/<waktu>.<ekstensi>".

insert into storage.buckets (id, name, public, file_size_limit)
values ('chat-media', 'chat-media', true, 22000000)
on conflict (id) do update set public = true, file_size_limit = 22000000;

-- Siapa pun yang sudah masuk boleh mengunggah hanya ke folder miliknya sendiri.
drop policy if exists "chat_media_insert_own" on storage.objects;
create policy "chat_media_insert_own" on storage.objects
  for insert to authenticated
  with check (bucket_id = 'chat-media' and (storage.foldername(name))[1] = auth.uid()::text);

-- Pemilik boleh menghapus file miliknya.
drop policy if exists "chat_media_delete_own" on storage.objects;
create policy "chat_media_delete_own" on storage.objects
  for delete to authenticated
  using (bucket_id = 'chat-media' and (storage.foldername(name))[1] = auth.uid()::text);

-- Bucket publik: file bisa dibaca lewat alamat publiknya tanpa policy tambahan.
