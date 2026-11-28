package com.example

import android.app.Application
import com.example.data.local.SessionPreferences
import com.example.data.local.ShareTimeDatabase
import com.example.data.repository.ShareTimeRepository

class ShareTimeApp : Application() {
    val database: ShareTimeDatabase by lazy { ShareTimeDatabase.getInstance(this) }
    val sessionPreferences: SessionPreferences by lazy { SessionPreferences(this) }
    val repository: ShareTimeRepository by lazy {
        ShareTimeRepository(database.shareTimeDao(), sessionPreferences)
    }
}
