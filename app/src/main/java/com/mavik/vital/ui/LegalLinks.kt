package com.mavik.vital.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.graphics.Color

/** Public pages for the Privacy Policy and Terms. Change SITE_URL if the website lives elsewhere. */
object LegalLinks {
    const val SITE_URL = "https://pvhkr7.github.io/Vital"
    const val PRIVACY_URL = "$SITE_URL/privacy.html"
    const val TERMS_URL = "$SITE_URL/terms.html"
}

/** "By signing in you agree to the Terms of Use and Privacy Policy." with both tappable. */
@Composable
fun AgreementText(style: TextStyle, textColor: Color, linkColor: Color, modifier: Modifier = Modifier) {
    val link = TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
    val text = buildAnnotatedString {
        append("By signing in you agree to the ")
        withLink(LinkAnnotation.Url(LegalLinks.TERMS_URL, link)) { append("Terms of Use") }
        append(" and ")
        withLink(LinkAnnotation.Url(LegalLinks.PRIVACY_URL, link)) { append("Privacy Policy") }
        append(".")
    }
    Text(text = text, style = style.copy(color = textColor), modifier = modifier)
}
