package com.goreecloud.litebrowser.ui

import com.goreecloud.litebrowser.core.Isolation
import com.goreecloud.litebrowser.core.LiteApp

fun sessionLine(app: LiteApp) = when (app.isolation) {
    Isolation.OWN -> "Own session"
    Isolation.SPACE -> "${app.space} session"
    Isolation.SHARED -> "Shared session"
    Isolation.BURNER -> "Burner, erased when closed"
}
