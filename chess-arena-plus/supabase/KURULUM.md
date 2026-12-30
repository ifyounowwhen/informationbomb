# Supabase kurulumu

Uygulamadaki hesap özellikleri bu dört adım tamamlanınca çalışır. Hiçbiri mevcut veriyi silmez veya
değiştirmez.

## 1. Veritabanı kuralları

Panel → **SQL Editor** → `migrations/20261229000000_accounts.sql` dosyasının tamamını yapıştırıp
çalıştırın. Dosya tek işlemdir: hata verirse hiçbir değişiklik kalmaz.

Bir kez çalışır. "already exists" veya "duplicate key" hatası, eklenecek nesnelerden birinin zaten var
olduğunu gösterir: ya kurulum daha önce yapılmıştır ya da aynı adda başka bir kural vardır. Var olanı
silmeden önce ne olduğuna bakın.

"could not create unique index" hatası, tabloda aynı kullanıcı adının iki kez bulunduğu anlamına gelir.
Şu sorgu hangileri olduğunu gösterir:

```sql
select lower(username), count(*) from public."User Profiles" group by 1 having count(*) > 1;
```

## 2. Bağlantı adresleri

Panel → **Authentication → URL Configuration → Redirect URLs** listesine ikisini de ekleyin:

```
com.chessarenaplus.app://auth/confirm
com.chessarenaplus.app://auth/reset
```

Eklenmezse e-postadaki bağlantılar uygulamayı değil "Site URL" adresini açar.

## 3. Hesap silme fonksiyonu

Panel → **Edge Functions → Deploy a new function → Via Editor**. Ad tam olarak `delete-account`
olmalı; içeriğe `functions/delete-account/index.ts` dosyasını yapıştırın.

Fonksiyonun ayarlarında **Verify JWT** seçeneğini kapatın. Oturumu fonksiyon kendisi doğrular; bu
seçenek yeni tür imza anahtarı kullanan projelerde geçerli oturumları da reddedebilir.

Anahtar girmeniz gerekmez: `SUPABASE_SERVICE_ROLE_KEY` değişkenini fonksiyona Supabase verir. Bu
anahtarı uygulamaya, depoya veya sohbete yazmayın. Projede eski tür (legacy) API anahtarları
kapatılırsa fonksiyon çalışmaz.

## 4. E-posta gönderimi

Supabase'in yerleşik e-posta servisi yalnızca deneme içindir: saatte birkaç e-posta gönderir ve yalnızca
Supabase ekibinizdeki adreslere ulaşır. Denemeyi Supabase'e kayıtlı e-postanızla yapabilirsiniz.
Uygulamayı başkalarına açmadan önce **Authentication → Emails → SMTP Settings** bölümünden kendi SMTP
servisinizi bağlamanız gerekir.

SMTP ayarlarında **Sender name** alanına `Chess Arena Plus` yazın. Gönderen adı ve adresi yalnızca bu
bölümden değişir; yerleşik servis Supabase'in kendi adını ve adresini kullanır.

E-posta metinleri **Authentication → Emails → Templates** altındadır:

| Şablon | Konu | Gövde |
|---|---|---|
| Confirm signup | `Chess Arena Plus – E-posta Adresinizi Doğrulayın` | `templates/confirmation.html` |
| Reset password | `Chess Arena Plus – Şifre Sıfırlama Talebi` | `templates/recovery.html` |

`{{ .ConfirmationURL }}` ifadelerini değiştirmeyin: doğrulama bağlantısı, token ve uygulamaya dönüş adresi
bunun içindedir. Metindeki "1 saat", paneldeki bağlantı süresidir (3600 saniye); süre değişirse metin de
değişmelidir. 3 Haziran 2026'dan sonra açılan ücretsiz projelerde şablonlar ancak SMTP bağlandıktan sonra
düzenlenebilir.

## Şifre kuralı

Uygulama, panelde seçili kuralı bekler (**Authentication → Sign In / Providers → Email**): en az 12
karakter; küçük harf, büyük harf, rakam ve sembol. Panelde değiştirirseniz `AccountRules.isValidPassword`
ve ilgili metinler de değişmelidir.

## Güvenlik özeti

| Kural | Nerede uygulanır |
|---|---|
| Oyuncu yalnızca kendi profilini değiştirir | RLS, kısıtlayıcı politika |
| Yalnızca `username` ve `Avatar_url` yazılabilir | sütun yetkisi |
| Kullanıcı adı benzersizdir ve biçimi denetlenir | benzersiz dizin, CHECK |
| Avatar dış bağlantı olamaz; en çok 1 MB JPEG yüklenir | CHECK, depo sınırı |
| Hesabı yalnızca sahibi, şifresiyle siler | `delete-account` |
