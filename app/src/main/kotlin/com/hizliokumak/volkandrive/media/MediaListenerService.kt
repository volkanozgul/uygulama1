package com.hizliokumak.volkandrive.media

import android.service.notification.NotificationListenerService

/**
 * Bu servis HİÇBİR bildirimi okumaz veya işlemez. Android, bir uygulamanın çalan müziğin oturum bilgisine
 * (parça adı) erişebilmesi için bildirim erişimi verilmiş bir bileşen ister; bu sınıf yalnızca o kapıdır.
 * Kullanıcı erişimi vermezse müzik kontrol düğmeleri yine çalışır, sadece parça adı gösterilemez.
 */
class MediaListenerService : NotificationListenerService()
