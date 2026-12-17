package moe.telecom.xbclient

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import moe.telecom.neto.sdk.NetoCard
import moe.telecom.neto.sdk.NetoDialog
import moe.telecom.neto.sdk.NetoMarkdown
import moe.telecom.neto.sdk.NetoUpdateDialog

@Composable
internal fun XbClientDialogs(state: XbClientUiState, viewModel: XbClientViewModel) {
    val context = LocalContext.current
    NetoDialog(
        show = state.rewardAdLoading,
        title = stringResource(R.string.reward_watch),
        summary = stringResource(R.string.reward_ad_loading),
        onDismissRequest = { viewModel.cancelRewardAdRequest() }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            TextButton(
                onClick = { viewModel.cancelRewardAdRequest() },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(android.R.string.cancel)) }
        }
    }
    NetoDialog(
        show = state.rewardCreditedDialog,
        title = stringResource(R.string.reward_credited_title),
        summary = if (state.rewardCreditedContent.isBlank()) {
            stringResource(R.string.reward_credited_message)
        } else {
            state.rewardCreditedContent
        },
        onDismissRequest = viewModel::dismissRewardCreditedDialog
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            NetoCard(
                modifier = Modifier.size(58.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(Modifier.fillMaxWidth().height(58.dp), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(R.drawable.ic_gift),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSecondaryContainer),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = viewModel::dismissRewardCreditedDialog,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors()
            ) {
                Text(stringResource(android.R.string.ok))
            }
        }
    }
    NetoUpdateDialog(
        show = state.updateAvailable,
        title = stringResource(R.string.update_title),
        version = stringResource(R.string.update_message, BuildConfig.VERSION_NAME.removeSuffix(".debug"), state.latestReleaseVersion),
        notes = state.latestReleaseNotes,
        downloadStatus = if (state.downloadingUpdate) state.updateDownloadStatus.ifEmpty { "正在下载更新…" } else null,
        percent = state.updateDownloadPercent,
        error = state.updateDownloadError,
        onDismissRequest = viewModel::dismissUpdateDialog,
    ) {
        TextButton(
            onClick = viewModel::dismissUpdateDialog,
            modifier = Modifier.weight(1f)
        ) { Text(if (state.downloadingUpdate) "后台下载" else stringResource(R.string.common_later)) }
        Button(
            onClick = { viewModel.openUpdatePage(context) },
            modifier = Modifier.weight(1f),
            enabled = !state.downloadingUpdate,

        ) { Text(if (state.downloadingUpdate) "下载中…" else stringResource(id = if (state.latestDownloadUrl.isEmpty()) R.string.update_open_release else R.string.update_download)) }
    }
    NetoDialog(
        show = state.noticeDialog,
        title = stringResource(R.string.section_announcement),
        onDismissRequest = viewModel::dismissNotices,
        scrollContent = false,
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (state.notices.isEmpty()) {
                    item { Text(stringResource(id = if (state.noticesLoading) R.string.notice_loading else R.string.notice_empty)) }
                } else {
                    items(state.notices) { notice -> NoticeCard(notice) }
                }
            }
            TextButton(
                onClick = viewModel::dismissNotices,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.common_close)) }
        }
    }
}

@Composable
internal fun NoticeCard(notice: NoticeItem) {
    NetoCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        if (notice.title.isNotBlank()) {
            Text(notice.title, style = MaterialTheme.typography.titleLarge)
        }
        if (notice.content.isNotBlank()) {
            if (notice.title.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
            }
            NetoMarkdown(notice.content)
        }
        if (notice.createdAt > 0L) {
            Spacer(Modifier.height(8.dp))
            Text(formatUnixTime(notice.createdAt), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
