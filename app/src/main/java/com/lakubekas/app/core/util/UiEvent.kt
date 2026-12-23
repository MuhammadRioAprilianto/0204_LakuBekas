package com.lakubekas.app.core.util

/**
 * Kejadian satu kali dari ViewModel ke layar (dikirim lewat Channel, bukan StateFlow),
 * misalnya menampilkan Snackbar atau kembali ke layar sebelumnya setelah menyimpan.
 */
sealed interface UiEvent {
    data class ShowMessage(val text: UiText) : UiEvent

    /** Tutup layar ini (popBackStack) lalu tampilkan pesan bila ada. */
    data class Finish(val message: UiText? = null) : UiEvent

    data class OpenProduct(val id: Int) : UiEvent
    data class OpenOffer(val id: Int) : UiEvent
    data class OpenTransaction(val id: Int) : UiEvent
}
