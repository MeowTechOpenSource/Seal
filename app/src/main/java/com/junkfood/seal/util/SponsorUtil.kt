package com.junkfood.seal.util

import androidx.annotation.CheckResult

object SponsorUtil {
    @CheckResult
    fun getSponsors(): Result<SponsorData> =
        Result.failure(UnsupportedOperationException("Sponsor feed is disabled"))
}
