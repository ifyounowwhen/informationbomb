# Chess Arena Plus – Oyun Kuralları

Bu belge istemci ve sunucunun ortak sözleşmesidir. Canlı oyunda son sözü sunucu söyler.
**[Öneri]** işaretli değerler ürün kararıdır ve onay bekler.

## 1. Gösterimler

- Konum: FEN (altı alan). Hamle iletimi: UCI (`e2e4`, `e7e8q`, rok için `e1g1`). Arşiv: PGN.
- Arayüz Türkçe taş harfleri kullanır: Ş şah, V vezir, K kale, F fil, A at. Dosya biçimleri
  (FEN, UCI, PGN) her zaman İngilizce harflidir.

## 2. Hamle kuralları

- Şahını tehdit altında bırakan hamle yasa dışıdır.
- **Rok:** Şah ve ilgili kale hiç oynamamış, araları boş, şah tehdit altında değil ve geçtiği ile vardığı
  kareler tehdit altında değil. Kalenin tehdit altında olması veya geçtiği b karesinin tehdit altında
  olması roka engel değildir.
- **Geçerken alma:** Yalnızca iki kare süren piyonun hemen ardından gelen hamlede yapılabilir. Alma
  sonucunda şah açığa çıkıyorsa yasa dışıdır.
- **Terfi:** Son yataya ulaşan piyon vezir, kale, fil veya ata dönüşür. Seçimsiz hamle reddedilir;
  sunucu varsayılan olarak vezir atamaz.

## 3. Oyunun bitişi

| `reason` | Koşul | Sonuç |
|---|---|---|
| `checkmate` | Şah tehdit altında, yasal hamle yok | Mat eden kazanır |
| `stalemate` | Şah tehdit altında değil, yasal hamle yok | Beraberlik |
| `resignation` | Oyuncu terk eder | Rakip kazanır |
| `timeout` | Süre biter, rakibin mat potansiyeli var | Rakip kazanır |
| `timeout_insufficient` | Süre biter, rakip hiçbir yasal hamle dizisiyle mat edemez | Beraberlik |
| `insufficient_material` | İki taraf da mat edemez | Beraberlik |
| `threefold` | Aynı konum üçüncü kez; sırası gelen oyuncu talep eder | Beraberlik |
| `fivefold` | Aynı konum beşinci kez | Otomatik beraberlik |
| `fifty_move` | İki tarafın 50'şer hamlesinde piyon hamlesi ve alma yok; talep edilir | Beraberlik |
| `seventyfive_move` | Aynı koşul 75 hamle | Otomatik beraberlik |
| `agreement` | Teklif kabul edilir | Beraberlik |
| `abandonment` | Bağlantı kopar, bekleme süresi dolar | Rakip kazanır |
| `aborted` | İlk hamleler yapılmadan iptal | Sonuç yok; ELO ve XP yok |

- Son hamle mat ediyorsa mat, 75 hamle kuralından ve süre bitişinden önce gelir.
- Konum tekrarı; taş dizilimi, sıra, rok hakları ve *gerçekten yapılabilen* geçerken alma hakkı
  aynıysa sayılır.
- Yetersiz materyal: şah-şah, şah+fil-şah, şah+at-şah ve tüm filleri aynı renk karede olan konumlar.
  İki at tek başına bu listede değildir.
- Beraberlik teklifi rakibin hamlesiyle düşer.

## 4. Saat

- Süre ayarları: 1+0, 2+1, 3+0, 3+2, 5+0, 10+0, 15+10 ve özel süre.
- Her oyuncunun saati kendi ilk hamlesinden sonra işler **[Öneri]**. İlk hamle için 30 saniye tanınır, yapılmazsa
  oyun `aborted` olur **[Öneri]**.
- Artış, hamle kabul edildikten sonra eklenir. Süresi biten oyuncu artış alamaz.
- Süre sunucunun monoton saatiyle ölçülür. İstemcinin gönderdiği zaman dikkate alınmaz.
- Kopan bağlantı saati durdurmaz. `abandonment` bekleme süresi 60 saniyedir **[Öneri]**.

### Kategori

Tahmini süre = başlangıç + 40 × artış (saniye). Kodda: `TimeControl.category`.

| Kategori | Tahmini süre | Hazır ayarlar |
|---|---|---|
| Bullet | < 180 | 1+0, 2+1 |
| Blitz | 180–479 | 3+0, 3+2, 5+0 |
| Rapid | ≥ 480 | 10+0, 15+10 |

Özel süre: 1–60 dakika, 0–60 saniye artış **[Öneri]**. Özel süreli oyunlar derecesizdir **[Öneri]**.

## 5. Renk ataması

Eşleşmede renk, iki oyuncunun son oyunlarındaki dengeye göre, eşitlikte rastgele verilir. Seçimi
sunucu yapar. Özel oyunda davet eden beyaz, siyah veya rastgele seçebilir.

## 6. ELO

- Yalnızca dereceli canlı maçlar etkiler. Bullet, Blitz ve Rapid ayrıdır. Hesabı sunucu yapar.
- Beklenen skor: `E = 1 / (1 + 10^((R_rakip − R) / 400))`; yeni puan: `R + K × (S − E)`.
- Başlangıç 1200; K ilk 30 oyunda 40, sonra 20, 2400 üzerinde 10; alt sınır 100 **[Öneri]**.
- İki oyuncunun puanı da oyun öncesi değerlerden hesaplanır.

## 7. XP

XP yalnızca ilerleme göstergesidir. ELO'ya dönüştürülemez, eşleştirmeyi etkilemez, azalmaz.

| Kaynak | XP **[Öneri]** |
|---|---|
| Canlı maç: galibiyet / beraberlik / mağlubiyet | 30 / 20 / 10 |
| Bilgisayara karşı galibiyet: Kolay / Zor / Usta | 10 / 20 / 40 |
| Ders tamamlama (ilk kez) | 25 |
| Bulmaca (ilk kez) | 5 |
| Günlük görev, başarım | içerikte tanımlı |

`aborted` oyun XP vermez. 10 hamleden kısa süren terkler XP vermez **[Öneri]**. Bilgisayar maçları
için günlük üst sınır 200 XP'dir **[Öneri]**.

## 8. Bilgisayara karşı oyun

| Seviye | Ayar | Ölçüm |
|---|---|---|
| Kolay | 2 derinlik; en iyi 8 hamleden, iyiye ağırlık veren rastgele seçim | Yalnızca taş alan basit bir oyuncuya karşı 22,5/24 |
| Zor | `UCI_Elo` 1800, hamle başına 0,5 sn | `UCI_Elo` 1350'ye karşı 23,5/24 |
| Usta | Tam güç, hamle başına 1 sn | – |

- Ölçümler Stockfish 15.1 ile geliştirme bilgisayarında, 24'er maçla ve Zor için hamle başına 0,05 sn
  ile yapıldı. `UCI_Elo` motorun kendi ölçeğidir, uygulamadaki ELO ile aynı değildir.
- Kolay için ayrı yöntem gerekir: Stockfish'in en düşük `UCI_Elo` değeri (1350), 3 derinlikli daha güçlü
  bir Kolay denemesini bile 22/24 yendi.
- Geri alma, sıra yeniden insana gelene kadar gider.
- Bilgisayar beraberlik teklifi kabul etmez; kuralların verdiği beraberlik talep edilebilir.
- Terk eden her zaman insandır, bilgisayar düşünürken de terk edilebilir.
- Bu oyunlar derecesizdir. XP, hesap ve sunucu geldiğinde eklenecektir (bkz. DATABASE.md, bölüm 6).
