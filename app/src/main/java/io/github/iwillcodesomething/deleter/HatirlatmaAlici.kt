package io.github.iwillcodesomething.deleter

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import deleter.motor.Hatirlatma

/**
 * V3: kullanıcının açtığı hatırlatma. Zamanı gelince yalnızca bildirim gösterir;
 * Deleter kendiliğinden hiçbir şey silmez, kullanıcı Instagram'da kendisi başlatır.
 */
class HatirlatmaAlici : BroadcastReceiver() {
    companion object {
        private const val KANAL = "hatirlatma"
        private const val METIN = "metin"
        private const val EYLEM = "io.github.iwillcodesomething.deleter.HATIRLAT"

        private fun bekleyen(c: Context, metin: String?): PendingIntent {
            val i = Intent(c, HatirlatmaAlici::class.java).setAction(EYLEM).apply { if (metin != null) putExtra(METIN, metin) }
            return PendingIntent.getBroadcast(c, 1, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        /**
         * Tek bir hatırlatma kurar (öncekinin yerine) ve zamanını saklar; telefon yeniden başlarsa
         * [onReceive] yeniden kurar. Tam zamanlı alarm izni gerekmez; birkaç dakika kayabilir.
         */
        fun kur(c: Context, zaman: Long, metin: String) {
            val k = Kayit(c)
            k.hatirlatmaZamani = zaman
            k.hatirlatmaMetni = metin
            alarm(c, zaman, metin)
        }

        private fun alarm(c: Context, zaman: Long, metin: String) {
            val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.set(AlarmManager.RTC, zaman, bekleyen(c, metin))
        }

        fun iptal(c: Context) {
            Kayit(c).hatirlatmaZamani = 0L
            val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(bekleyen(c, null))
        }
    }

    override fun onReceive(c: Context, intent: Intent) {
        val k = Kayit(c)
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                when (Hatirlatma.acilista(k.hatirlat, k.hatirlatmaZamani, System.currentTimeMillis())) {
                    Hatirlatma.Acilis.YOK -> Unit
                    Hatirlatma.Acilis.YENIDEN_KUR -> alarm(c, k.hatirlatmaZamani, k.hatirlatmaMetni)
                    Hatirlatma.Acilis.SIMDI_GOSTER -> {
                        k.hatirlatmaZamani = 0L
                        goster(c, k.hatirlatmaMetni.ifBlank { null })
                    }
                }
            }
            EYLEM -> {
                k.hatirlatmaZamani = 0L
                if (k.hatirlat) goster(c, intent.getStringExtra(METIN))
            }
        }
    }

    private fun goster(c: Context, metin: String?) {
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(KANAL, "Deleter hatırlatmaları", NotificationManager.IMPORTANCE_DEFAULT))
        val ac = PendingIntent.getActivity(
            c, 2, Intent(c, AnaEkran::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val b = Notification.Builder(c, KANAL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Deleter")
            .setContentText(metin ?: "Devam edebilirsin.")
            .setStyle(Notification.BigTextStyle().bigText(metin ?: "Devam edebilirsin."))
            .setContentIntent(ac)
            .setAutoCancel(true)
        try {
            nm.notify(1, b.build())
        } catch (e: SecurityException) {
            // Bildirim izni verilmemiş: sessizce geç.
        }
    }
}
