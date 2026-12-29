# Chess Arena Plus

Türkçe, ücretsiz Android satranç platformu. Aynı telefonda iki kişi veya üç seviyede
bilgisayara karşı, internetsiz ve hesapsız oynanabilir. İsteyen e-postayla hesap açar, kullanıcı adı ve
avatar seçer. Canlı oyun, satranç saati ve eğitim içerikleri henüz yoktur.

Hesap özellikleri için Supabase tarafında bir kez [kurulum](supabase/KURULUM.md) yapılmalıdır.

Android Studio'da bu klasörü (`chess-arena-plus/`) açın veya:

```
./gradlew testDebugUnitTest lintDebug assembleDebug
./gradlew assemblePreview   # telefonda deneme: yayın gibi iyileştirilir, debug anahtarıyla imzalanır
```

Gerekenler: JDK 21, Android SDK, NDK ve CMake (sürümler `gradle/libs.versions.toml` içinde; Android
Studio eksikleri kurmayı önerir). SDK yolu `local.properties` veya `ANDROID_HOME` ile verilir.

- [Mimari](ARCHITECTURE.md)
- [Veritabanı tasarımı](DATABASE.md)
- [Oyun kuralları](GAME_RULES.md)

## Lisans

GPLv3 ([LICENSE](LICENSE)). Uygulama, GPLv3 lisanslı Stockfish 15.1 motorunu içerir
([ayrıntı](app/src/main/cpp/stockfish/OKUBENI.md)). İleride ayrı bir program olarak yazılacak oyun
sunucusu bu klasörün lisansına dâhil değildir.
