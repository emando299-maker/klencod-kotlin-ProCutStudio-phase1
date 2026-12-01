package com.procut.studio.ui

import androidx.annotation.StringRes

data class UiMessage(@StringRes val res: Int, val args: List<Any> = emptyList())
