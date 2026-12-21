package com.lakubekas.app

import android.app.Application
import com.lakubekas.app.di.AppContainer

/**
 * Kelas Application: membuat [AppContainer] satu kali saat aplikasi dibuka.
 * ViewModel mengambil dependensi (repository, session) dari container ini.
 */
class LakuBekasApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
