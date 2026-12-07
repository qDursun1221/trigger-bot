# Test Planı ve Uyumluluk Notları (Fabric 1.21.11)

> Bu dosyadaki testler **sizin ortamınızda** çalıştırılmak içindir. Mod Minecraft/Fabric
> bağımlılıklarına ihtiyaç duyduğundan, geliştirme sırasında yalnızca söz dizimi, dil anahtarı,
> JSON ve saf mantık (ClickTimer) kontrolleri otomatik yapılabildi; oyun içi testler yapılmadı.

## Neden sunucu yazılımından bağımsız çalışması beklenir
- Mod yalnızca istemcidedir (`"environment": "client"`). Sunucuya **özel paket, kanal veya plugin mesajı göndermez**.
- Saldırı için vanilla `attackEntity` çağrısını, kamera için vanilla `changeLookDirection` çağrısını kullanır;
  sunucu normal bir saldırı ve normal bir hareket/bakış paketi görür.
- Paper, Spigot, Purpur, Folia ve proxy'ler (Velocity, BungeeCord) bu yüzden modu ayrıca tanımak zorunda değildir.
  Fabric Loader'ın standart istemci markası dışında modun eklediği bir kimlik yoktur.
- Bilinen etki: oyuncu listesinde (tab) görünmeyen oyuncular (bazı minigame/vanish/NPC eklentileri) hedef sayılmaz.

## Yerel test sunucusu (önerilen)
1. Paper (veya Spigot / Purpur) 1.21.11 sunucusunu yerelde kurun; `server.properties` içinde `online-mode=false`, `pvp=true`.
2. İki istemci açın: biri modlu (Fabric 1.21.11 + Fabric API + bu mod), diğeri herhangi bir istemci.
3. Modlu istemcide sunucuyu `localhost` ile ekleyin ve `config/triggerbot.json` içindeki `allowedServers` listesine `"localhost"` yazın.
4. Aşağıdaki kontrol listesini uygulayın.

## Kontrol listesi
| # | Senaryo | Beklenen |
|---|---|---|
| 1 | Sunucuya bağlan, bağlantı kopmadan 5 dk oyna | Atılma, "Invalid packet", log hatası yok |
| 2 | `allowedServers` boşken bağlan, modülleri aç | Etkisiz; GUI üstünde "Pasif" yazar |
| 3 | `localhost` listedeyken Netop aç, netherite kılıç/balta tut | Yalnızca diğer oyuncuya, bekleme dolunca vurur |
| 4 | Aynı anda Aim + Netop aç, saldırı tuşunu basılı tut | Kamera yumuşakça yaklaşır, vuruşlar bekleme süresine uyar, çift vuruş yok |
| 5 | Zombi, inek, armor stand yanında dur | Hiçbirine vurmaz ve kamerayı çevirmez |
| 6 | V ile oyuncuyu kilitle; ikinci oyuncu araya girsin | Aim ve Netop yalnızca kilitli oyuncuya çalışır |
| 7 | Kilitli oyuncu ölsün / çıksın / uzaklaşsın | Ölünce hemen, diğerlerinde ayarlanan süre sonra kilit bırakılır, mesaj görünür |
| 8 | Aim açıkken fareyi hızla çevir | Aim ~0.5 sn durur, kontrol sende kalır |
| 9 | Kalkan/yemek kullan | Aim ve Netop duraklar |
| 10 | Bağlantıyı kes, tekrar bağlan | Kilit ve zamanlayıcılar sıfırlanmış olur |
| 11 | `triggerbot.json`'u bozup başlat | Oyun açılır, hazır profiller yüklenir, `.bak` oluşur |
| 12 | GUI: sekmeleri gez, her düğme ve kaydırıcıyı değiştir, kapat, oyunu yeniden başlat | Ayarlar korunur |
| 12b | Sword + W-Tap açık, W'ye basılı koşarken vur | Vuruştan sonra yalnızca 1 tick yavaşlama, sonra koşu devam eder; W'yi bırakmışsan tuş hiç basılı hale gelmez |
| 13 | F3 ile FPS izle, modüller açık/kapalı | Fark gözle görülür değil |

## Sunucu yazılımı notları
- **Paper / Spigot / Purpur / Folia:** vanilla istemci davranışı; ek ayar gerekmez.
- **Velocity / BungeeCord:** proxy, modlu istemciyi vanilla gibi iletir. `allowedServers` içine proxy adresini yazın.
- **ViaVersion/ViaBackwards:** istemci 1.21.11 olduğu sürece paketler değişmez.
- **Sunucu içi anti-cheat / PvP eklentileri:** bu modun amacı onlarla etkileşmek değildir; çoğu sunucu otomatik saldırı
  ve nişan yardımını kurallarıyla yasaklar. Sunucu sahibinin yazılı izni yoksa listeye eklemeyin.
