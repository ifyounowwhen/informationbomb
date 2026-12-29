# Chess Arena Plus – Mimari

Durum işaretleri: **[Var]** kodda çalışıyor · **[Plan]** henüz yazılmadı · **[Karar]** onay bekliyor.

## 1. Genel görünüm

```
Android uygulaması ──HTTPS──▶ Supabase (Auth, PostgreSQL, Storage)         [Var]
        │                          ▲
        └──WebSocket──▶ Oyun sunucusu (Node.js + TypeScript) ── service role ┘   [Plan]
                               └──▶ Firebase Cloud Messaging                 [Plan]
```

| Bileşen | Sorumluluk |
|---|---|
| Android | Arayüz, bilgisayara karşı oyun, yerel hamle ön kontrolü |
| Oyun sunucusu | Eşleştirme, hamle doğrulama, saat, sonuç, ELO, XP. Tek otorite budur. |
| Supabase | Kimlik, kalıcı veri, RLS ile okuma, arkadaş/bildirim akışları (Realtime) |

Canlı hamleler Supabase Realtime'dan değil, oyun sunucusunun WebSocket'inden geçer: her
hamlenin yayımlanmadan önce doğrulanması ve saatin sunucuda tutulması gerekir.

## 2. Android katmanları

```
feature (Compose + ViewModel) ──▶ domain (modeller, repository arayüzleri) ◀── data
            └──▶ core (tema, bileşenler, gezinme)
```

- `domain` saf Kotlin'dir; Android, Compose, Hilt veya `data` bilmez.
- `data`, `domain` arayüzlerini uygular. Eşleme `di/AppModule` içindedir.
- ViewModel tek bir değişmez `UiState`'i `StateFlow` ile yayar; ekran olayları fonksiyonla iletir.
- Ekranlar ikiye ayrılır: `XRoute` (ViewModel'e bağlı) ve `XScreen` (yalnızca parametre alır).

### Klasörler

```
chess-arena-plus/
├── gradle/libs.versions.toml        tüm sürümler
└── app/src/main/java/com/chessarenaplus/app/
    ├── ChessArenaApplication.kt, MainActivity.kt
    ├── di/                          Hilt modülleri
    ├── core/designsystem/theme/     renk, yazı, tema
    ├── core/designsystem/component/ ChessBoard, satırlar, ekran gövdesi
    ├── core/navigation/             beş sekme ve NavHost
    ├── domain/model/                Move, ChessGame, BoardPosition, TimeControl...
    ├── domain/chess/                ChessRules arayüzü ve beraberlik kuralları
    ├── domain/repository/           arayüzler
    ├── data/opening/                yerel açılış listesi
    ├── domain/engine/, data/engine/ bilgisayar rakibi arayüzü ve Stockfish bağlantısı
    ├── data/chess/, data/game/      kural kütüphanesi bağlantısı, yerel oyun kaydı
    ├── domain/account/              AccountManager: oturum ve profilin tek kaynağı
    ├── data/{account,auth,profile}/ Supabase bağlantısı, hata çevirisi, fotoğraf hazırlama
    └── feature/{about,account,computer,game,home,play,training,leaderboard,profile}/
```

Şimdilik tek Gradle modülü vardır. Kod büyüdüğünde ilk ayrılacak parçalar satranç çekirdeği
(`:chess`) ve Stockfish'tir (`:engine`). Sunucu, `chess-arena-plus/backend/` altında kurulacaktır.
Boş klasör veya iskelet önceden oluşturulmaz.

### Modül – yer eşlemesi

| Modül | Yer | Sekme | Durum |
|---|---|---|---|
| Home | `feature/home` | Ana Sayfa | [Var] |
| Aynı cihazda iki kişi | `feature/game` | Oyna (tam ekran) | [Var] |
| Computer Chess | `feature/computer`, `feature/game` | Oyna | [Var] |
| Online Chess, Private Games, Tournaments | `feature/play` altında | Oyna | [Plan], tanıtım ekranı var |
| Chess Training | `feature/training` | Eğitim | [Plan], tanıtım ekranı var |
| Leaderboard, XP and League | `feature/leaderboard` | Sıralama | [Plan], tanıtım ekranı var |
| Player Profile | `feature/profile`, `feature/account` | Profil | [Var] |
| Friends, Game History, Settings | `feature/profile` altında | Profil | [Plan], tanıtım satırı var |
| Authentication | `feature/account` | sekme dışı | [Var] |
| Notifications | `feature/notifications` + FCM servisi | sekme dışı | [Plan] |

## 3. Tasarım sistemi [Var]

- Marka renkleri `Color.kt` içindedir. Ekranlar `MaterialTheme.colorScheme` rollerini kullanır;
  yalnızca iki temada da sabit kalan yeşil kart ve tahta marka rengine doğrudan bağlanır.
- Altın ve ahşap rengi krem zemin üzerinde metin için yeterli kontrast vermez. Altın yalnızca yeşil
  zeminde veya dolgu olarak kullanılır. Kontrast `ColorContrastTest` ile korunur (WCAG AA, 4.5:1).
- Dinamik renk (Material You) kapalıdır; marka kimliği cihaz duvar kâğıdına göre değişmez.
- Taş çizimleri projeye özgüdür; üçüncü taraf lisansı taşımaz.

### Tahtanın akıcılığı

Dokunmaya tepki, ana iş parçacığının ne kadar boş olduğuna bağlıdır. Korunması gereken kurallar:

- Taş seçimi yalnızca tahtayı yeniler. Diğer bileşenler seçimi içermeyen durumu alır (`GameScreen`).
- Tahta üç katmandır: kareler, duran taşlar, hareketli taş. Animasyon karesinde yalnızca sonuncusu çizilir.
- Koordinat yazıları bir kez ölçülür. `TextMeasurer` önbelleği varsayılan olarak 8 kayıt tutar; 16
  yazıyı her karede ölçmek bu yüzden önbelleği boşa çıkarır.
- Bilgisayar hamlesinin kural hesabı arka planda yapılır; ekrana hazır durum verilir.
- Hız, debug değil `preview` paketinde değerlendirilir.

## 4. Çoklu dil [Var]

Tüm metinler `res/values/strings.xml` içindedir ve varsayılan dil Türkçedir. Yeni dil,
`values-en/` gibi bir klasörle eklenir. `domain` ve `data` metin değil kimlik döndürür
(örn. `OpeningId.SICILIAN`), çeviri arayüzde yapılır. Sunucu da hata metni değil hata kodu gönderecektir.

## 5. Satranç kuralları ve Stockfish

- **[Var]** Yasal hamle ve SAN, `ChessRules` arayüzünün arkasındaki `io.github.wolfraam:chessgame`
  (MIT, Maven Central) ile üretilir. chesslib yalnızca JitPack'te yayımlandığı için seçilmedi.
- **[Var]** Beraberlik kuralları `DrawRules` içindedir; kütüphane talep edilen ve otomatik
  beraberliği ayırmaz.
- **[Var]** `ChessGame` değişmezdir. Her hamle FEN'den hesaplanır, geri alma önceki duruma döner.
- **Dikkat:** Kütüphanenin PGN dışa aktarma ve açılış kitabı sınıfları Android 8–13'te bulunmayan
  Java çağrıları kullanır. PGN aşamasında bu sınıflar doğrudan kullanılmamalı veya desugaring eklenmelidir.
- **[Plan]** Sunucuda aynı kuralların TypeScript karşılığı gerekir. İki taraf ortak FEN/hamle test
  dosyalarıyla (perft dâhil) sınanacaktır.

### Bilgisayar rakibi [Var]

- Stockfish 15.1 kaynağı `app/src/main/cpp/stockfish` içindedir ve CMake ile üç ABI için derlenir.
  Klasik değerlendirme kullanılır; böylece yaklaşık 100 MB'lık sinir ağı dosyası gerekmez.
- Motor kütüphane değil, ayrı bir süreçtir. Android yalnızca `lib*.so` adlı dosyaları çalıştırılabilir
  klasöre çıkardığı için `libstockfish.so` adını taşır (`useLegacyPackaging` bu yüzden açıktır).
- `UciEngine` süreçle konuşur; iptalde veya zaman aşımında süreci kapatır, sonraki istekte yeniden
  başlatır. `StockfishPlayer` seviyeleri uygular. Arayüz yalnızca `ComputerPlayer`'ı bilir.
- Motorun önerdiği hamle de `ChessRules`'tan geçer.
- Testler aynı kaynağı geliştirme bilgisayarı için derleyip gerçek motorla çalışır (Windows'ta atlanır).

**Lisans kararı:** Android uygulaması GPLv3'tür. Yeni bağımlılıklar GPLv3 ile uyumlu olmalıdır.

## 6. Canlı oyun akışı [Plan]

1. İstemci Supabase JWT'siyle WebSocket açar; sunucu imzayı doğrular.
2. Eşleşmede sunucu renkleri atar, `games` kaydını açar ve başlangıç durumunu yayımlar.
3. İstemci `{gameId, ply, uci}` gönderir. Sunucu sırayla şunları kontrol eder: oyuncu bu oyunda mı,
   sıra onda mı, `ply` beklenen değer mi, süresi var mı, hamle yasal mı.
4. Geçerliyse hamle ve kalan süreler kaydedilir, ardından iki tarafa yayımlanır.
5. `ply` sayesinde yeniden gönderilen hamle ikinci kez oynanmaz. Bağlantısı kopan istemci tam durumu yeniden ister.
6. Oyun bitince sonuç, ELO ve XP tek bir veritabanı işleminde yazılır (bkz. DATABASE.md).

İstemcinin saati yalnızca görseldir; süre aşımına sunucu karar verir.

## 7. Hesap [Var]

- `AccountManager` uygulama genelindeki tek hesap durumudur (`Loading`, `Guest`, `SignedIn`). Ekranlar
  Supabase'i bilmez. Ağ bağlantıları `di/AccountModule` içindedir; arayüz testleri bu modülü değiştirir.
- Yerel oyunlar (`PreferencesGameRepository`) hesabı bilmez; giriş, çıkış ve silme onlara dokunmaz.
- SDK, uygulama arka plana geçince oturumu bellekten bırakır. Oturum isteyen her çağrı bu yüzden
  `signedInCall` ile yapılır; önce oturumun yeniden okunmasını bekler.
- Bağlantı yokken yenilenemeyen oturum çıkış sayılmaz.
- E-posta bağlantıları (`com.chessarenaplus.app://auth/...`) yalnızca PKCE koduyla oturum açar. Bağlantının
  içindeki hazır oturum anahtarları kabul edilmez; yoksa bir bağlantı kullanıcıyı yabancı hesaba sokabilirdi.

## 8. Güvenlik

- Android'e yalnızca herkese açık Supabase `publishable` anahtarı girer. `service_role` ve FCM sunucu
  anahtarları yalnızca sunucu ortam değişkenlerindedir. `.gitignore` anahtar dosyalarını dışarıda tutar.
- XP, ELO ve sonuç tablolarına istemciden yazılamaz.
- Android yedeklemesi kapalıdır; oturum bilgisi yedeğe çıkmaz. [Var]

## 9. Hata yönetimi [Var]

`supabaseCall`, ağ ve sunucu istisnalarını `AccountError` değerlerine çevirir; arayüz bunları Türkçe
metne eşler. `data` dışına başka istisna çıkmaz.

## 10. Test

| Test | Kapsam |
|---|---|
| `PlayableChessBoardTest` | yalnızca değişen karelerin yenilenmesi, kayan parmakla dokunma |
| `LibraryChessRulesTest` | tüm kurallar; python-chess ile üretilmiş 60 oyunla karşılaştırma |
| `GameViewModelTest` | seçim, terfi, geri alma, terk, beraberlik, kayıt |
| `StockfishPlayerTest` | gerçek motor: seviyeler, iptal, zaman aşımı, yeniden başlatma |
| `ComputerGameTest` | ekrandan gerçek motora karşı oynama |
| `LocalGameTest` | ekranda dokunarak ve sürükleyerek oynama (Robolectric) |
| `PreferencesGameRepositoryTest` | oyun kaydı |
| `TimeControlTest`, `BoardPositionTest`, `MoveTest` | alan kuralları |
| `LocalOpeningRepositoryTest` | veri katmanı |
| `HomeViewModelTest` | durum üretimi, yerel tarih |
| `ColorContrastTest` | okunabilirlik |
| `MainNavigationTest` | gerçek Activity + Hilt + gezinme (Robolectric) |
| `AccountTest` | kayıt, giriş, profil, şifre sıfırlama, silme; yerel oyunların korunması |
| `AccountManagerTest`, `AuthViewModelTest` | hesap durumu, form kuralları |
| `SupabaseAccountTest` | gerçek SDK ve sahte ağ: hata çevirisi, oturum ve bağlantı güvenliği |
| `AndroidPhotoEncoderTest` | kırpma, yön, konum bilgisinin silinmesi |

Aynı testler GitHub Actions'ta da çalışır (`.github/workflows/chess-arena-plus.yml`).

Çalıştırma: `./gradlew testDebugUnitTest lintDebug assembleDebug`
