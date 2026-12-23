package com.judokit.android.examples.feature.result

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.judokit.android.examples.R
import com.judokit.android.examples.ui.theme.JudoKitAndroidTheme

/** Test tag of the result property list. */
const val RESULT_LIST_TAG = "result_list"

/** Test tag of the result property row at [index]. */
fun resultItemTag(index: Int) = "result_item_$index"

/**
 * Lists the properties of [result]. An item with a sub-result opens it on click; any other item
 * is passed to [onItemClick] on long click, to copy its value.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    result: Result,
    snackbarHostState: SnackbarHostState,
    onItemClick: (ResultItem) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(result.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(RESULT_LIST_TAG),
            contentPadding = innerPadding,
        ) {
            itemsIndexed(
                items = result.items,
                // Rows with a sub-result have an arrow and no value: reuse each shape only for its own kind.
                contentType = { _, item -> item.subResult != null },
            ) { index, item ->
                ResultItemRow(
                    item = item,
                    onClick = { onItemClick(item) },
                    modifier = Modifier.testTag(resultItemTag(index)),
                )
                if (index < result.items.lastIndex) HorizontalDivider()
            }
        }
    }
}

@Composable
private fun ResultItemRow(
    item: ResultItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasSubResult = item.subResult != null
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { if (hasSubResult) onClick() },
                    onLongClick = if (hasSubResult) null else onClick,
                ).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
            )
            if (!hasSubResult) {
                Text(
                    text = item.value,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (hasSubResult) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right_24dp),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
@Suppress("UnusedPrivateMember") // Rendered by the IDE.
private fun ResultScreenPreview() {
    JudoKitAndroidTheme {
        ResultScreen(
            result =
                Result(
                    title = "JudoResult",
                    items =
                        listOf(
                            ResultItem("receiptId", "1234567890"),
                            ResultItem("result", "Success"),
                            ResultItem("cardDetails", "", Result("CardDetails", emptyList())),
                        ),
                ),
            snackbarHostState = remember { SnackbarHostState() },
            onItemClick = {},
            onBack = {},
        )
    }
}
