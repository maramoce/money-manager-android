package com.camera.qrscanner.barcode.platform

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.camera.qrscanner.barcode.data.notification.BankNotificationParser
import com.camera.qrscanner.barcode.data.repository.MoneyRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Docs Phần 2 — lắng nghe thông báo MB Bank, đẩy sang [MoneyRepository.matchIncomingTransfer]
 * để tự khớp nợ + tự tạo giao dịch Thu khi khớp đúng.
 *
 * BẮT BUỘC làm thêm ngoài file này để chạy được (chưa có AndroidManifest.xml để mình tự thêm):
 * 1. Đăng ký service trong AndroidManifest.xml:
 *    <service
 *        android:name=".platform.BankNotificationListenerService"
 *        android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"
 *        android:exported="true">
 *        <intent-filter>
 *            <action android:name="android.service.notification.NotificationListenerService" />
 *        </intent-filter>
 *    </service>
 * 2. Người dùng phải tự cấp quyền thủ công 1 lần: Cài đặt > Ứng dụng > Quyền truy cập đặc biệt
 *    > Truy cập thông báo > bật cho app này (không xin được qua runtime permission dialog thông thường).
 * 3. Double-check lại [BankNotificationParser.MB_BANK_PACKAGE] đúng package thật của app MB Bank
 *    trên máy bạn (Cài đặt > Ứng dụng > MB Bank > xem package name).
 */
@AndroidEntryPoint
class BankNotificationListenerService : NotificationListenerService() {

    @Inject
    lateinit var repo: MoneyRepository

    // Noti bắn 2 lần cho cùng 1 giao dịch (docs: bank hay update lại noti) → nhớ theo key vài phút
    // gần nhất để không match/tạo giao dịch trùng.
    private val recentlyHandled = LinkedHashSet<String>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != BankNotificationParser.MB_BANK_PACKAGE) return
        val text = sbn.notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return

        val dedupeKey = "$text|${sbn.postTime / 60_000}" // làm tròn theo phút
        if (!recentlyHandled.add(dedupeKey)) return
        if (recentlyHandled.size > 50) recentlyHandled.iterator().let { it.next(); it.remove() }

        CoroutineScope(Dispatchers.IO).launch {
            repo.matchIncomingTransfer(text)
        }
    }
}