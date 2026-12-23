package com.lagradost.quicknovel.ui.export

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream4.compose.rounded
import com.lagradost.quicknovel.R
import com.mihon.material.padding

private val minimumTouchTarget = 48.dp

@Composable
fun EpubExportButton(
    modifier: Modifier = Modifier,
    working: Boolean,
    onClick: () -> Unit,
) {
    val actionLabel = stringResource(R.string.export_epub)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minimumTouchTarget)
            .rounded()
            .clickable(
                enabled = !working,
                onClickLabel = actionLabel,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (working) {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(24.dp)
                    .padding(2.dp),
                color = MaterialTheme.colorScheme.onBackground,
                strokeWidth = 3.0.dp,
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_export_epub),
                contentDescription = null,
            )
        }
        Text(
            text = stringResource(
                if (working) R.string.export_epub_working else R.string.export_epub
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(MaterialTheme.padding.medium),
        )
    }
}
