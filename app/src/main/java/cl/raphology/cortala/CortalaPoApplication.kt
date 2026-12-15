package cl.raphology.cortala

import android.app.Application
import cl.raphology.cortala.di.AppContainer

class CortalaPoApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
