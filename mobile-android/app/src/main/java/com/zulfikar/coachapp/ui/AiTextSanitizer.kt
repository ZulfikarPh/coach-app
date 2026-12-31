package com.zulfikar.coachapp.ui

object AiTextSanitizer {
    fun sanitize(raw: String): String {
        return raw
            .replace("high_risk", "risiko cedera tinggi", ignoreCase = true)
            .replace("medium_risk", "risiko sedang", ignoreCase = true)
            .replace("low_risk", "risiko rendah", ignoreCase = true)
            .replace("moderate_risk", "risiko sedang", ignoreCase = true)
            .replace("YELLOW", "WASPADA")
            .replace("GREEN", "SIAP")
            .replace("RED", "ISTIRAHAT")
            .replace(Regex("(?i)sesuai protokol anti-repetisi,?\\s*"), "")
            .replace(Regex("(?i)protokol anti-repetisi"), "pertimbangan keselamatan latihan")
            .replace(Regex("(?i)\\bsystem prompt\\b"), "panduan pelatih")
            .replace(Regex("(?i)\\bguardrail\\b"), "batas aman")
            .replace("*", "").trim()
    }

    fun formatFriendlyError(raw: String?): String {
        val msg = raw?.lowercase().orEmpty()
        return when {
            msg.isBlank() -> "Terjadi kendala sementara. Silakan coba lagi."
            "belum diberikan" in msg || (("read_steps" in msg || "read_sleep" in msg || "read_resting_heart_rate" in msg) && "permission" in msg) ->
                "Izin Health Connect belum terdeteksi lengkap. Coba buka ulang aplikasi atau tekan Sync."
            "securityexception" in msg || "permission" in msg ->
                "Izin akses data belum aktif. Silakan cek pengaturan izin aplikasi lalu coba lagi."
            "timeout" in msg || "timed out" in msg ->
                "Koneksi ke server terlalu lama. Periksa jaringan lalu coba lagi."
            "unable to resolve host" in msg || "failed to connect" in msg || "network" in msg ->
                "Tidak dapat terhubung ke server. Periksa koneksi internet Anda."
            "401" in msg || "unauthorized" in msg ->
                "Sesi login telah berakhir. Silakan masuk kembali."
            "500" in msg || "502" in msg || "503" in msg ->
                "Server sedang sibuk. Silakan coba beberapa saat lagi."
            else -> sanitize(raw!!)
        }
    }
}
