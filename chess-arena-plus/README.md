# Chess Arena Plus

Türkçe, ücretsiz Android satranç platformu. Şu an 2. aşamadadır: aynı telefonda iki kişi, tüm
kurallarıyla satranç oynayabilir. Canlı oyun, bilgisayara karşı oyun, satranç saati, hesap ve eğitim
içerikleri henüz yoktur.

Android Studio'da bu klasörü (`chess-arena-plus/`) açın veya:

```
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Gerekenler: JDK 21 ve Android SDK. SDK yolu `local.properties` veya `ANDROID_HOME` ile verilir.

- [Mimari](ARCHITECTURE.md)
- [Veritabanı tasarımı](DATABASE.md)
- [Oyun kuralları](GAME_RULES.md)
