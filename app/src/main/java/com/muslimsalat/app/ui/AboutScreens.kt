package com.muslimsalat.app.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.muslimsalat.app.BuildConfig
import com.muslimsalat.app.Config
import com.muslimsalat.app.R
import com.muslimsalat.app.store.Tip
import com.muslimsalat.app.store.TipState
import com.muslimsalat.app.store.TipStatus

@Composable
fun AboutScreen(tips: TipState, open: (Route) -> Unit, onBack: (() -> Unit)?) {
    val p = LocalPalette.current
    val context = LocalContext.current
    Page(stringResource(R.string.about), onBack) {
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Logo(88.dp, 22.dp)
            Txt(stringResource(R.string.app_name), Type.heading(24))
            Txt(stringResource(R.string.version, BuildConfig.VERSION_NAME), Type.small, p.muted)
        }
        if (Config.SUPPORT_ENABLED && tips.shown) {
            ListPanel(border = p.goldLine) {
                Line(stringResource(R.string.support), stringResource(R.string.optional_tips), icon = Icons.heart, onClick = { open(Route.SUPPORT) }, last = true)
            }
        }
        ListPanel {
            Line(stringResource(R.string.privacy), stringResource(R.string.privacy_short), icon = Icons.lock, onClick = { open(Route.PRIVACY) }, minHeight = 68.dp)
            Line(stringResource(R.string.website), "muslimsalat.com", icon = Icons.compass, onClick = { context.openUrl(Config.WEBSITE) })
            Line(stringResource(R.string.credits), stringResource(R.string.credits_about), icon = Icons.info, onClick = { open(Route.LICENCES) }, last = true)
        }
    }
}

@Composable
fun PrivacyScreen(onBack: (() -> Unit)?) {
    Page(stringResource(R.string.privacy), onBack) {
        listOf(R.string.privacy_1, R.string.privacy_2, R.string.privacy_3, R.string.privacy_4).forEach {
            Panel { Txt(stringResource(it)) }
        }
    }
}

@Composable
fun LicencesScreen(onBack: (() -> Unit)?) {
    val p = LocalPalette.current
    Page(stringResource(R.string.credits), onBack) {
        listOf(
            R.string.credit_fraunces, R.string.credit_inter, R.string.credit_amiri,
            R.string.credit_android, R.string.credit_adhan,
        ).forEach { Panel { Txt(stringResource(it), Type.small) } }
        Txt(stringResource(R.string.credit_times), Type.small, p.muted)
    }
}

@Composable
private fun TipButton(tip: Tip, buy: (String) -> Unit, modifier: Modifier) {
    val p = LocalPalette.current
    val label = stringResource(R.string.support_with, tip.price)
    androidx.compose.foundation.layout.Box(
        modifier.heightIn(min = 64.dp).tap(enabled = tip.available) { buy(tip.id) }
            .border(1.dp, if (tip.available) p.goldLine else p.line, CardShape)
            .semantics(mergeDescendants = true) { contentDescription = label }
            .testTag(tip.id),
        Alignment.Center,
    ) {
        Txt(tip.price, Type.row.copy(fontSize = Type.heading(20).fontSize, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), if (tip.available) p.ink else p.dim)
    }
}

/** SPEC section 8: reached only through About, and everything stays free. */
@Composable
fun SupportScreen(tips: TipState, buy: (String) -> Unit, start: () -> Unit, onBack: (() -> Unit)?) {
    val p = LocalPalette.current
    LaunchedEffect(Unit) { start() }
    Page("", onBack) {
        val narrow = Modifier.widthIn(max = 320.dp)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Glyph(Icons.heart, 68.dp, p.gold)
            Heading(stringResource(R.string.support), 30, align = TextAlign.Center)
            Txt(stringResource(R.string.support_free), Type.large, modifier = narrow, align = TextAlign.Center)
            Txt(stringResource(R.string.support_if), Type.body, p.muted, narrow, TextAlign.Center)
        }
        when (tips.status) {
            TipStatus.THANKS -> Notice(Icons.check, stringResource(R.string.thank_you), stringResource(R.string.thank_you_text), tone = Tone.OK)
            TipStatus.PENDING -> Notice(Icons.info, stringResource(R.string.pending_title), stringResource(R.string.pending_text))
            TipStatus.FAILED -> Notice(Icons.warn, stringResource(R.string.failed_title), stringResource(R.string.failed_text))
            TipStatus.NONE -> Unit
        }
        tips.tips.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { TipButton(it, buy, Modifier.weight(1f)) }
            }
        }
        Txt(stringResource(R.string.support_optional), Type.small, p.muted, Modifier.fillMaxWidth().padding(horizontal = 12.dp), TextAlign.Center)
    }
}
