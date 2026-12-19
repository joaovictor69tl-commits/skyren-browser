package com.skyren.browser.core.data

fun shouldRecordHistory(isIncognito: Boolean): Boolean = !isIncognito

fun canSaveBookmark(isIncognito: Boolean): Boolean = !isIncognito
