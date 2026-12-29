# Chess Arena Plus – Veritabanı Tasarımı

Durum: hesap ve profil bölümü [migration](supabase/migrations/20261229000000_accounts.sql) olarak
yazılmıştır, geri kalanı tasarımdır. Kurulum adımları [supabase/KURULUM.md](supabase/KURULUM.md) içindedir.

Aşağıda `profiles` diye geçen tablonun canlı projedeki adı `"User Profiles"`, avatar sütununun adı
`"Avatar_url"`'dir; ikisi de tırnakla yazılır. Şu an yalnızca `id`, `username`, `"Avatar_url"` ve
`created_at` sütunları vardır. Arkadaşlık ve sıralama gelene kadar oyuncu yalnızca kendi profilini okur.

## 1. İlkeler

1. **İstemci güvenilmezdir.** XP, ELO, oyun, hamle ve sonuç yalnızca sunucu tarafından yazılır.
2. **RLS her tabloda açıktır.** Politika yoksa erişim yoktur.
3. **XP bir defterdir.** Kaynak `xp_transactions`'tır; `profiles.xp_total` ondan türeyen toplamdır.
4. **Aynı ödül iki kez yazılamaz.** Tekrarlar benzersiz kısıtlarla engellenir.
5. Kimlikler `uuid`, zamanlar `timestamptz` (UTC), süreler milisaniyedir.

## 2. Tablolar

### Oyuncu

| Tablo | Başlıca sütunlar | Kısıt ve not |
|---|---|---|
| `profiles` | `id` → `auth.users`, `username`, `avatar_url`, `country`, `locale`, `xp_total`, `created_at` | `username` büyük/küçük harf duyarsız benzersiz; e-posta burada tutulmaz |
| `player_ratings` | `player_id`, `category`, `rating`, `games_played`, `peak_rating`, `updated_at` | PK (`player_id`, `category`) |
| `xp_transactions` | `id`, `player_id`, `amount`, `source`, `source_id`, `created_at` | UNIQUE (`player_id`, `source`, `source_id`) |

`category`: `bullet`, `blitz`, `rapid`. `source`: `lesson`, `puzzle`, `computer_game`, `online_game`, `daily_task`, `achievement`.

### Oyun

| Tablo | Başlıca sütunlar | Kısıt ve not |
|---|---|---|
| `games` | `id`, `mode`, `white_id`, `black_id`, `category`, `initial_ms`, `increment_ms`, `rated`, `status`, `current_fen`, `ply`, `white_ms`, `black_ms`, `turn_started_at`, `tournament_id`, `started_at`, `ended_at` | `white_id <> black_id`; bilgisayar oyununda motor tarafı NULL ve `rated = false` |
| `game_moves` | `game_id`, `ply`, `uci`, `san`, `fen_after`, `clock_ms`, `played_at` | PK (`game_id`, `ply`); değiştirilemez |
| `game_results` | `game_id`, `result`, `reason`, `white_rating_before/after`, `black_rating_before/after`, `pgn` | PK `game_id`: bir oyunun tek sonucu olur |
| `matchmaking_queue` | `player_id`, `category`, `initial_ms`, `increment_ms`, `rated`, `rating`, `queued_at` | PK `player_id`: oyuncu aynı anda tek kuyruktadır |

`mode`: `matchmaking`, `private`, `tournament`, `computer`. `status`: `active`, `finished`, `aborted`.
`result`: `white`, `black`, `draw`. `reason` değerleri GAME_RULES.md'dedir.

### Sosyal

| Tablo | Başlıca sütunlar | Kısıt ve not |
|---|---|---|
| `friendships` | `requester_id`, `addressee_id`, `status`, `created_at` | çift başına tek kayıt: UNIQUE (`least(..)`, `greatest(..)`) |
| `game_invites` | `id`, `sender_id`, `recipient_id`, `code`, süre alanları, `rated`, `status`, `expires_at` | `recipient_id` NULL ise kodla katılınır; `code` benzersiz |
| `messages` | `id`, `sender_id`, `recipient_id`, `game_id`, `body`, `created_at` | uzunluk sınırı; alıcı veya oyun dolu olmalı |
| `notifications` | `id`, `player_id`, `type`, `payload`, `read_at`, `created_at` | metin değil tür + veri; çeviri istemcide |
| `user_blocks` | `blocker_id`, `blocked_id`, `created_at` | PK çift; eşleşme, mesaj ve daveti engeller |
| `reports` | `id`, `reporter_id`, `reported_id`, `game_id`, `reason`, `details`, `status`, `created_at` | yalnızca moderasyon okur |

### Gelişim ve turnuva

| Tablo | Başlıca sütunlar | Kısıt ve not |
|---|---|---|
| `achievements` | `id`, `code`, `xp_reward`, `criteria` | içerik tablosu |
| `user_achievements` | `player_id`, `achievement_id`, `unlocked_at` | PK çift |
| `lessons` | `id`, `slug`, `level`, `position`, `content`, `xp_reward`, `published` | `content` dil anahtarlı JSON |
| `puzzles` | `id`, `fen`, `solution_uci`, `themes`, `difficulty`, `xp_reward` | çözüm istemciye açık sütun olarak verilmez |
| `lesson_progress` | `player_id`, `lesson_id`, `status`, `completed_at` | PK çift |
| `tournaments` | `id`, `name`, `format`, süre alanları, `starts_at`, `status`, `max_players` | |
| `tournament_players` | `tournament_id`, `player_id`, `score`, `tiebreak`, `joined_at` | PK çift |
| `daily_tasks` | `id`, `code`, `target`, `xp_reward`, `active` | |
| `user_daily_tasks` | `player_id`, `task_id`, `task_date`, `progress`, `completed_at` | PK üçlü; gün sınırını sunucu belirler |

FCM için ayrıca `device_tokens` (`player_id`, `token`, `updated_at`), bulmaca ödülünün tekrarını
izlemek için `puzzle_attempts` gerekecektir. İkisi de ilk talimattaki listede yoktur; ilgili aşamada
önerilecektir.

## 3. Dizinler

- `games (white_id, started_at desc)` ve `(black_id, started_at desc)`: oyun geçmişi
- `games (status) where status = 'active'`: sunucu yeniden başlayınca kurtarma
- `player_ratings (category, rating desc)`: sıralama
- `matchmaking_queue (category, initial_ms, increment_ms, rated, rating)`: eşleştirme
- `notifications (player_id, created_at desc) where read_at is null`

## 4. RLS

| Tablo | Okuma | İstemciden yazma |
|---|---|---|
| `profiles` | giriş yapan herkes | kendi satırı; yalnızca `username`, `avatar_url`, `country`, `locale` |
| `player_ratings` | giriş yapan herkes | yok |
| `xp_transactions` | kendi satırları | yok |
| `games`, `game_moves` | oyuncular; bitmiş oyunlar herkese | yok |
| `game_results` | giriş yapan herkes | yok |
| `matchmaking_queue` | kendi satırı | yok (oyun sunucusu üzerinden) |
| `friendships` | iki taraf | istek gönder, kabul et, sil |
| `game_invites` | iki taraf | yok (oyun sunucusu üzerinden) |
| `messages` | iki taraf | gönderen olarak ekle; engel kontrolü politikada |
| `notifications` | kendi satırları | yalnızca `read_at` |
| `user_blocks` | engelleyen | ekle, sil |
| `reports` | yok | ekle |
| `achievements`, `lessons`, `daily_tasks`, `tournaments` | herkese (yayımlanmış olanlar) | yok |
| `puzzles` | çözüm sütunu hariç | yok |
| `user_achievements`, `lesson_progress`, `user_daily_tasks` | kendi satırları | yok |
| `tournament_players` | giriş yapan herkes | yok (oyun sunucusu üzerinden) |

RLS satır düzeyindedir, sütunu kısıtlamaz. Bu yüzden `xp_total` gibi alanlar sütun yetkisiyle korunur:

```sql
alter table profiles enable row level security;

create policy profiles_read on profiles for select to authenticated using (true);
create policy profiles_update_own on profiles for update to authenticated
  using (id = (select auth.uid())) with check (id = (select auth.uid()));

revoke insert, update, delete on profiles from anon, authenticated;
grant update (username, avatar_url, country, locale) on profiles to authenticated;
```

## 5. Oyunu bitirme işlemi

`finish_game(...)` tek işlemde çalışır ve yalnızca `service_role` çağırabilir:

1. `games` satırını kilitle (`for update`). `status <> 'active'` ise hiçbir şey yapmadan çık.
2. `game_results` ekle, `games.status` değerini güncelle.
3. Dereceliyse iki `player_ratings` satırını sabit sırada (`player_id`) kilitle ve güncelle.
4. `xp_transactions` ekle (`on conflict do nothing`); yalnızca eklenen miktarı `xp_total`'a yansıt.

```sql
revoke execute on function finish_game from public, anon, authenticated;
grant execute on function finish_game to service_role;
```

## 6. Bilgisayar maçı XP'si

Bu maçlar cihazda oynanır, dolayısıyla istemcinin "kazandım" demesi kanıt değildir. Hamle listesi
sunucuya gönderilir, yasallığı ve sonucu orada tekrar hesaplanır, günlük XP üst sınırı uygulanır. Bu
yöntem hileyi zorlaştırır ama tamamen önlemez. XP'nin ELO'dan ayrı olması zararı sınırlar.

## 7. Hesap silme

`delete-account` Edge Function oturumu ve şifreyi doğrular; avatar dosyalarını, profil satırını ve
`auth.users` kaydını siler. Telefondaki oyunlar hesaba bağlı olmadığı için kalır.

Canlı oyun geldiğinde rakiplerin oyun geçmişi bozulmasın diye oyun kayıtları kalmalı, oyuncu kimliği
anonimleştirilmelidir; oyun tablolarının yabancı anahtarları buna göre kurulacaktır.
