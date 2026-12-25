/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii

import android.app.Application
import com.app.kimchii.data.AppGraph
import com.app.kimchii.data.DatabaseBuilderFactory
import com.app.kimchii.data.createAppGraph

/** Lives as long as the app's process, so it is where the long-lived objects are built and kept. */
class KimchiiApp : Application() {

    /** The app's shared objects (repository, auth, sync), built once per process. */
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = createAppGraph(DatabaseBuilderFactory(this))
    }
}
