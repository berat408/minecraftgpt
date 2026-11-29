# Custom Menu (custommenu)
Minecraft menülerini kendi fotoğraf, video, GIF ve müziklerinle kişiselleştir!

İkon ChatGPT tarafından tasarlandı (assets/ klasöründe).

## Durum (dürüst tablo)
| Parça | Durum |
|---|---|
| Ortak çekirdek (common/): ayarlar, kayıt, klasör tarama, dosya kopyalama | Yazıldı, derlenmedi |
| Forge 1.20.1: PNG/JPG gösterme (ana menü, ESC, game over), arka planda yükleme | Yazıldı, TEST EDİLMEDİ |
| Ayar ekranı (mod + 4 ekran), kendi dosya yöneticisi (gezinme, arama, boyut, kopyalama) | Forge 1.20.1'de yazıldı, TEST EDİLMEDİ |
| Küçük önizlemeler | Yok |
| GIF animasyonu (en fazla 480px genişlik, ~48 MB kare belleği) | Forge 1.20.1'de yazıldı, TEST EDİLMEDİ |
| MP3 çalma (JLayer + OpenAL, ekran açıkken çalar, ~3-4 dk üstü kesilir) | Forge 1.20.1'de yazıldı, TEST EDİLMEDİ |
| MP4 video (JCodec, sadece H.264, sessiz; ses için ayrı MP3 seçilir) | Forge 1.20.1'de yazıldı, TEST EDİLMEDİ |
| Ana menü görseli (panorama yerine geçirme, reflection ile) | Yazıldı, TEST EDİLMEDİ |
| Intro ekranı (Mojang yüklemesinden sonra, ana menüden önce; dokununca atlanır) | Forge 1.20.1'de yazıldı, TEST EDİLMEDİ |
| Bitiş ekranı (Ender ejderhası sonrası kredi yazıları) | Görsel yazıların üstüne yarı saydam çizilir (oyunun kendi arka planı opak olduğu için) |
| Sistem dosya seçicisi | Yapılmayacak (kendi yönetici yeterli) |
| Fabric 1.20.1, NeoForge 1.21.1, Fabric 1.21.5, Fabric 26.3 | Sadece mod bilgisi + ikon |
| JAR | Yok (GitHub Actions ile derlenebilir: .github/workflows) |



## Sürüm 1.2.0
- Ses: biçim dosyanın içeriğine bakılarak seçilir (MP3 hatalara toleranslı, OGG, WAV, M4A/AAC). TEST EDİLMEDİ.
- Video: kareler zaman damgasına göre sıralanır, tempo zaman damgasıyla tutulur (ileri-geri takılma düzeltmesi). TEST EDİLMEDİ.
- Video sesi: ekran başına 'Video sesi' ayarı, videonun kendi AAC sesini çalar (JCodec, yansıma ile). TEST EDİLMEDİ.

## Sürüm 1.3.0
- FCL 'geçerli bir ResourcePackInfo yükleyemedi' hatası: modda pack.mcmeta yoktu; Forge 1.20.1 her mod JAR'ında bu dosyayı ister. Eklendi (pack_format 15).
- Tek medya oturumu: ana menü / ESC / bitiş / intro ekranına her girişte video+müzik sıfırdan ve birlikte başlar; çıkınca video oynatıcı, ses kaynağı ve video dokusu bırakılır.
- Video ve ses senkron başlar (video ilk kareyi gösterip sesi bekler). 'Video sesi' açıkken video döngüsünde ses de baştan başlar.
- Ses önbelleği: aynı müziğe tekrar girişte yeniden çözülmez; oyundayken ~1 dk sonra boşaltılır.
- DERLENMEDİ/OYUNDA TEST EDİLMEDİ: Minecraft/Forge bağımlılıkları olmadan sadece çekirdek + AudioPlayer sözdizimi kontrol edildi, GIF çözücü gerçek GIF ile çalıştırıldı.

## Sürüm 1.3.1
- Video sesi hatası (ClassNotFoundException ...EsdsBox): AAC ayar baytları artık dosyadan okunuyor (gerçek bir MP4 ile doğrulandı: 12 10 = AAC-LC 44100 Hz stereo).
- Ses akışlı çalıyor (0,5 sn'lik parçalar, OpenAL tampon kuyruğu): dev bellek dizileri yok, ses neredeyse anında başlar.
- Video: kare dizileri havuzdan, sıralama gerekmiyorsa kopyalama yok, çözme geri kalırsa anahtar kareye atlayıp sese yetişir.
- Intro: ilk 1,5 sn siyah ekran; oyunun açılış yükü bitmeden video/ses başlamaz.
- Derleme hatası (getPointer) önceki sürümde düzeltildi.
- DERLENMEDİ/OYUNDA TEST EDİLMEDİ (sadece sahte API'lerle sözdizimi + ASC okuyucu gerçek MP4 ile).

## Sürüm 1.4.0 (son güncelleme)
- Ana menü ve ESC menüsündeki 'Custom Menu' kısayol tuşu varsayılan olarak KAPALI (ayardan açılır). Ayarlara Minecraft'ın kendi Seçenekler ekranından, sol üstteki tuşla girilir.
- Menü Düzenleyici: ana menü ve ESC menüsü tuşları sürüklenir (fare/dokunmatik), konumlar config/custommenu/layout.properties'e kaydedilir; ekran dışına taşmaz; GUI ölçeği/çözünürlük değişince bozulmaz (konumlar özgün konuma göre kaydırma olarak saklanır); düzenlerken tuşlara tıklama çalışmaz; sıfırlama var.
- Cihaz Performansı: düşük donanım optimizasyonu (kapalı), video kalitesi (Yüksek/Orta/Düşük, varsayılan Yüksek = orijinal), video oynatma optimizasyonu (kapalı), ses-görüntü senkronu (açık). Hiçbiri kendiliğinden açılmaz, kalite kendiliğinden düşmez.
- Senkron: videonun kendi sesi çalıyorsa video SES SAATİNİ izler; geride kalırsa kare atlar, yetişemezse anahtar kareye atlar. Döngüde ses ve video birlikte baştan başlar.
- AAC: ses ayarı baytları (AudioSpecificConfig) dosyadan okunur ve standart 2 bayta kırpılır (ffmpeg ek baytları bazı çözücülerde 'profil bilinmiyor' hatasına yol açabilir); desteklenmeyen tür (HE-AAC) için kısa hata mesajı.
- Doğrulanan: çekirdek ve ses/video kodu sahte API'lerle derlendi; AAC ayar okuyucu 6 farklı gerçek MP4'te doğru; GIF çözücü gerçek GIF ile çalıştı.
- DOĞRULANAMAYAN: Minecraft/Forge ile gerçek derleme, oyun içi test, Redmi 13C / Tab S10 FE Plus testleri.

## Sürüm 1.5.0
- HATA DÜZELTİLDİ (hayalet tuşlar): ekrana sığdırılan medyanın dışındaki alan her karede silinmiyordu; düzenleyicide sürüklenen tuşlar yüzlerce kopya bırakıyor, ana menü kenarlarında eski oyun görüntüsü kalıyordu. Artık ana menü, düzenleyici, intro ve önizleme her karede önce siyaha boyanıyor.
- Medya Ayarları (5. ekran): Intro / Ana menü / ESC / Bitiş sekmeleri; görsel-GIF-video ve müzik ekle/değiştir/kaldır; tam ekran önizleme.
- ESC 'Arka planı karart' (varsayılan açık): kapalıyken karartmayan ESC ekranı kullanılır; sadece ESC menüsünü etkiler.
- Menü düzenleyici: seçili tuşta solda SİL, sağda G+/G-/Y+/Y- (genişlik/yükseklik); sınırlar 20-400 x 12-60 px; sıfırlama silinenleri geri getirir; İptal kaydetmeden çıkar.
- Video analizi: MP4 parçaları/codec okunur. H.265, AV1, VP9 ve sesiz/videosuz dosyalar için kısa Türkçe hata gösterilir (ham istisna yerine).
- YAPILMADI: otomatik video/ses dönüştürme (oyun içinde kodlayıcı yok; çalışıyormuş gibi gösterilmedi).
- Çalıştırılarak doğrulananlar: tüm proje sahte API'lerle derlendi; ses akışı sahte OpenAL ile çalıştırıldı (saat gerçek zamanı izliyor, döngü/rewind/durdur doğru); video senkronu sentetik çözücüyle (hızlı, yavaş, döngü) çalıştırıldı; MediaProbe 5 gerçek MP4'te doğru; GIF ve AAC ayar okuyucu gerçek dosyalarla.
- DOĞRULANAMAYANLAR: gerçek Forge derlemesi, oyun içi görünüm/dokunmatik, gerçek JCodec çözme hızı, Redmi 13C, MP3 (JLayer) çözme, 'Not a video track' hatasının JCodec'te yeniden üretilmesi.
