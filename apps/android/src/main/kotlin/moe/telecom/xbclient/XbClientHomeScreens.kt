package moe.telecom.xbclient

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.telecom.neto.sdk.NetoArrowPreference
import moe.telecom.neto.sdk.NetoCard
import moe.telecom.neto.sdk.NetoHomePane
import moe.telecom.neto.sdk.NetoNodesPane
import moe.telecom.neto.sdk.NetoSnapshot

@Composable
internal fun HomeScreen(
    state: XbClientUiState,
    snapshot: NetoSnapshot,
    actionError: String?,
    viewModel: XbClientViewModel,
    modifier: Modifier = Modifier,
) {
    NetoHomePane(
        snapshot = snapshot,
        client = viewModel.netoClient,
        onToggleConnect = viewModel::toggleVpn,
        onOpenNodes = { viewModel.openScreen(PassScreen.NODES) },
        onOpenProfiles = { viewModel.openScreen(PassScreen.PROFILE) },
        onOpenConnections = { viewModel.openScreen(PassScreen.CONNECTIONS) },
        actionError = actionError,
        applyStatusBarPadding = false,
        showProfilesSummaryWidget = false,
        modifier = modifier,
        extraHeaderSlot = {
            CommercialAccountHeaderCard(state, viewModel)
        },
        blockedContent = if (state.subscriptionBlocked) {
            { SubscriptionBlockedCard(state, viewModel) }
        } else {
            null
        },
    )
}

@Composable
internal fun NodesScreen(
    state: XbClientUiState,
    snapshot: NetoSnapshot,
    viewModel: XbClientViewModel,
    modifier: Modifier = Modifier,
) {
    NetoNodesPane(
        snapshot = snapshot,
        client = viewModel.netoClient,
        modifier = modifier,
        blockedContent = if (state.subscriptionBlocked) {
            { SubscriptionBlockedCard(state, viewModel) }
        } else {
            null
        },
    )
}

@Composable
private fun CommercialAccountHeaderCard(
    state: XbClientUiState,
    viewModel: XbClientViewModel,
) {
    val summaryParts = buildList {
        if (state.subscriptionSummary.isNotBlank()) add(state.subscriptionSummary)
        add(stringResource(R.string.balance_amount, formatMoney(state.balance, state.currencySymbol, state.currencyUnit)))
    }.joinToString(" · ")
    NetoCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
    ) {
        NetoArrowPreference(
            title = state.userEmail.ifBlank { stringResource(R.string.app_name) },
            summary = summaryParts,
            onClick = {
                val target = if (!PxBoardApi.enabled || "commerce" in state.nativeExtensions) {
                    PassScreen.PLANS
                } else {
                    PassScreen.PROFILE
                }
                viewModel.openScreen(target)
            },
            endActions = {
                IconButton(
                    onClick = viewModel::showNotices,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_notice),
                        contentDescription = stringResource(R.string.section_announcement),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            },
        )
    }
}

@Composable
private fun SubscriptionBlockedCard(
    state: XbClientUiState,
    viewModel: XbClientViewModel,
) {
    val blockTitle = stringResource(
        id = when (state.subscriptionBlockReason) {
            "suspended" -> R.string.panel_account_suspended
            SUBSCRIPTION_BLOCK_NO_PLAN -> R.string.subscription_no_plan_title
            SUBSCRIPTION_BLOCK_TRAFFIC -> R.string.subscription_traffic_exceeded_title
            else -> R.string.subscription_expired_title
        }
    )
    val blockDescription = stringResource(
        id = when (state.subscriptionBlockReason) {
            "suspended" -> R.string.panel_account_suspended_body
            SUBSCRIPTION_BLOCK_NO_PLAN -> R.string.subscription_no_plan_body
            SUBSCRIPTION_BLOCK_TRAFFIC -> R.string.subscription_traffic_exceeded_body
            else -> R.string.subscription_expired_body
        }
    )
    NetoCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(blockTitle, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(blockDescription, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (state.subscriptionSummary.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(state.subscriptionSummary, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    val target = when {
                        !PxBoardApi.enabled || "commerce" in state.nativeExtensions -> PassScreen.PLANS
                        "redeem" in state.nativeExtensions -> PassScreen.GIFT_CARDS
                        else -> PassScreen.PROFILE
                    }
                    viewModel.openScreen(target)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(),
            ) {
                Text(stringResource(R.string.subscription_redeem_button))
            }
        }
    }
}
