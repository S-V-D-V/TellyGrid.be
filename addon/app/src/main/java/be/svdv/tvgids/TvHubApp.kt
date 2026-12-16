package be.svdv.tvgids

import android.app.Application
import be.svdv.tvgids.data.Repository
import be.svdv.tvgids.ui.LogoLoader

class TvHubApp : Application() {
    lateinit var repo: Repository; private set
    lateinit var logos: LogoLoader; private set

    override fun onCreate() {
        super.onCreate()
        repo = Repository(this)
        logos = LogoLoader(this)
        repo.load()
    }
}
