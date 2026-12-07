# TriggerBot (Fabric 1.21.11) – Şeffaflık ve Uyumluluk Notları

## Ne yapar
- **TriggerNetop / TriggerSword**: crosshair'in üzerindeki geçerli oyuncuya, saldırı bekleme süresi dolunca vurur.
- **AimAssist**: saldırı tuşu basılıyken kamerayı hedefe doğru küçük, hız sınırlı adımlarla yaklaştırır.

## Hedefleme
- Tüm modüller **yalnızca oyuncu** hedefler. Hayvan, yaratık, armor stand ve oyuncu listesinde (tab) kayıtlı olmayan NPC/sahte oyuncular hedef sayılmaz (`core/PlayerTargets`).
- **Hedef kilidi** (Hedef sekmesi veya V tuşu): açıkken AimAssist yalnızca **senin seçtiğin tek oyuncuyu** takip eder, kendi kendine hedef değiştirmez.
  Yeni hedefi sen seçersin (V tuşu = nişangahtaki oyuncu, ya da menüden yakındaki oyuncular arasında gezinme).
- Kilit şu durumlarda otomatik bırakılır: hedef ölürse hemen; menzil/görüş dışında, oyundan çıkmış ya da geçersiz kalırsa ayarlanan süre (varsayılan 1.5 sn) sonra; bağlantı kopunca.
- Kilit diske yazılmaz, yalnızca oturum boyunca bellekte tutulur.
- AimAssist ve TriggerNetop aynı anda çalışabilir: AimAssist kamerayı hizalar, ardından Trigger saldırı kontrolü yapar. İkisi birbirinin ayarını/durumunu değiştirmez.

## Modül uyumu (AimAssist + Trigger)
- Görev paylaşımı: **AimAssist hedef takibini**, **Trigger saldırı zamanlamasını** yönetir.
- Sıra: AimAssist tick başında (`START_CLIENT_TICK`) kamerayı günceller, Trigger tick sonunda (`END_CLIENT_TICK`) hizalanmış kameraya göre saldırı kararı verir.
- Her tick'te en fazla bir Trigger profili karar verir (eldeki silahı kapsayan ilk profil: Netop, sonra Sword); iki profil birbirinin zamanlamasını bozmaz.
- Hedef filtresi tek yerde (`core/PlayerTargets`): tüm modüller aynı oyuncu tanımını kullanır.
- Hedef kilidi aktifken Trigger (varsayılan: "Hedef Kilidini Takip Et" açık) yalnızca kilitli oyuncuya vurur.

## Uyumluluk tasarımı
- **Varsayılan: çok oyunculu sunucularda pasif.** Modüller yalnızca tek oyunculu dünyada çalışır.
  Bir sunucuda kullanmak için `config/triggerbot.json` içindeki `allowedServers` listesine adresi
  **sen** eklersin (ör. `"allowedServers": ["benim-sunucum.example"]`). Sunucunun buna izin verdiğinden emin olmak sana aittir.
- Modda **tespit atlatma, gizleme, rastgele "insansılaştırma", paket manipülasyonu, menzil aşma** özelliği yoktur.
  Menzil en fazla 3.0 blok, CPS en fazla 12'dir ve her vuruş saldırı bekleme süresine bağlıdır.
- Mod, kendini gizlemez; log'a yüklendiğini yazar.

## Diske ve sisteme ne yapar
- Yazdığı tek dosya: `config/triggerbot.json` (bozuksa ilk kayıtta ek olarak `triggerbot.json.bak`). İçerik değişmediyse yazmaz.
- Ayrı thread, zamanlayıcı, ağ bağlantısı, reflection, dış kütüphane yoktur. Yalnızca Fabric'in client tick ve bağlantı-kopma olaylarına bağlanır.
- Mixin kullanmaz; oyun sınıflarını değiştirmez.

## Hata yönetimi
- Her modül `try/catch` ile çalışır: beklenmeyen hata olursa loglanır, o modül kapatılır, oyun çökmez.
- Bozuk config'te hazır profillerle açılır, bozuk dosya yedeklenir.
- Bağlantı kopunca hedef ve zamanlayıcı durumu sıfırlanır.
- Trigger profilleri aynı tick'te çift vuruş yapmaz; AimAssist ayrı çalışır. Oyuncu fareyi hızlı oynatırsa AimAssist kısa süre durur.

## Kendin denetle
Proje kökünde şu komut hiçbir sonuç döndürmemelidir:

    grep -rnE "Thread|Executor|java.util.Timer|HttpClient|URL\(|Socket|Runtime\.|ProcessBuilder|reflect|Unsafe" src/main/java

Kaynak toplam 15 küçük Java dosyasıdır; `config/`, `core/`, `gui/` paketlerine ayrılmıştır.

Test planı ve sunucu yazılımı notları: `TESTING.md`.

## Sunucu izni (GUI)
Çok oyunculuda menünün sağ üstünde "İzin Ver / İzni Kaldır" düğmesi çıkar. Düğme yalnızca **senin tıklamanla** bağlı olduğun sunucuyu `allowedServers` listesine ekler veya listeden çıkarır. Sunucu sahibinin izni olmayan yerde kullanma.

## W-Tap (Sword profilinde varsayılan açık)
Koşarken vurduktan sonra ileri tuşunu **tam 1 tick** bırakıp geri verir (`core/WTapController`). Yalnızca Trigger bir saldırı yaptıktan sonra, oyuncu koşuyor ve W'ye fiziksel olarak basıyorken çalışır; tuşu basılı hale getirmez, yalnızca fiziksel durumuna geri eşitler. İzin verilmeyen sunucuda, bağlantı kopunca ve hata durumunda iptal edilir. Menüde Netop/Sword sekmelerinde ayrı ayrı açılıp kapatılır.
- Hazır örnek config: example-config/triggerbot.json (.minecraft/config/ içine kopyala)

## Bilgisayara hiçbir şey kurmadan derleme (GitHub Actions)
1. Bu klasörü yeni bir GitHub deposuna yükle (web arayüzünden "Upload files" yeterli; `.github` klasörü dahil).
2. Depoda **Actions** sekmesi → "build" iş akışı otomatik çalışır (veya "Run workflow").
3. Bitince çalışmanın altındaki **Artifacts → triggerbot-jar** dosyasını indir, içinden `triggerbot-1.0.0.jar` dosyasını `.minecraft/mods` klasörüne at (`-sources.jar` olmayan).
