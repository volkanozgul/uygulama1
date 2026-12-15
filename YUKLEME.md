# GitHub'a yükleme ve APK alma

1. Bu zip'i bilgisayarda bir klasöre açın. İçinde doğrudan `app`, `core`, `gradle`, `gradlew`, `build.gradle.kts` ... görünmeli (iç içe fazladan klasör olmamalı).
2. GitHub'da depoyu açın > Add file > Upload files. Klasörün İÇİNDEKİ her şeyi (`.github` ve `gradle` klasörleri dahil) sürükleyip bırakın, Commit edin.
   - `.github` gizli klasördür; Windows'ta Dosya Gezgini > Görünüm > Gizli öğeler'i açın. Yüklenmezse APK iş akışı çalışmaz.
3. Depoda Actions > "Android debug APK" > Run workflow. Bitince sayfanın altındaki Artifacts bölümünden `volkanhocam-debug-apk` indirilir (zip içinde .apk).
4. Derleme hatası çıkarsa hata metnini olduğu gibi gönderin; birlikte düzeltiriz.
