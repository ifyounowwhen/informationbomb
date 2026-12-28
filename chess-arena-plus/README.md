# Chess Arena Plus

Türkçe, ücretsiz Android satranç platformu. Şu an 1. aşamadadır: temel uygulama, tema, gezinme ve
ana sayfa çalışır. Canlı oyun, bilgisayara karşı oyun, hesap ve eğitim içerikleri henüz yoktur.

Android Studio'da bu klasörü (`chess-arena-plus/`) açın veya:

```
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Gerekenler: JDK 17+ ve Android SDK. SDK yolu `local.properties` veya `ANDROID_HOME` ile verilir.

- [Mimari](ARCHITECTURE.md)
- [Veritabanı tasarımı](DATABASE.md)
- [Oyun kuralları](GAME_RULES.md)
