package moe.telecom.xbclient

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import moe.telecom.neto.sdk.NetoArrowPreference
import moe.telecom.neto.sdk.NetoCard
import moe.telecom.neto.sdk.NetoDropdownPreference
import moe.telecom.neto.sdk.NetoPreferenceCard
import moe.telecom.neto.sdk.formatNetoBytes

@Composable
internal fun ProfileScreen(state: XbClientUiState, viewModel: XbClientViewModel) {
    NetoCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(state.userEmail, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        val financeSummary = listOf(
            stringResource(R.string.balance_amount, formatMoney(state.balance, state.currencySymbol, state.currencyUnit)),
            stringResource(R.string.commission_amount, formatMoney(state.commissionBalance, state.currencySymbol, state.currencyUnit)),
        ).joinToString(" · ")
        Text(
            financeSummary,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        val subscriptionText = state.subscriptionSummary.ifEmpty {
            stringResource(id = if (state.subscribeUrl.isEmpty()) R.string.subscription_not_synced else R.string.subscription_synced)
        }
        Text(subscriptionText, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    NetoPreferenceCard {
        NetoArrowPreference(title = stringResource(R.string.page_gift_cards), onClick = { viewModel.openScreen(PassScreen.GIFT_CARDS) })
        NetoArrowPreference(title = stringResource(R.string.page_invite_details), onClick = { viewModel.openScreen(PassScreen.INVITE_DETAILS) })
        NetoArrowPreference(title = stringResource(R.string.page_tickets), onClick = { viewModel.openScreen(PassScreen.TICKETS) })
        NetoArrowPreference(title = stringResource(R.string.page_traffic_logs), onClick = { viewModel.openScreen(PassScreen.TRAFFIC_LOGS) })
        NetoArrowPreference(title = stringResource(R.string.page_account_security), onClick = { viewModel.openScreen(PassScreen.ACCOUNT_SECURITY) })
    }
    RewardAdSection(
        title = stringResource(R.string.reward_points_title),
        description = stringResource(R.string.reward_points_description),
        enabled = state.pointsRewardAdEnabled,
        scene = REWARD_SCENE_POINTS,
        state = state,
        viewModel = viewModel
    )
    NetoPreferenceCard {
        NetoArrowPreference(title = stringResource(R.string.common_settings), onClick = { viewModel.openScreen(PassScreen.SETTINGS) })
        NetoArrowPreference(title = stringResource(R.string.common_logout), onClick = viewModel::logout)
    }
}

@Composable
internal fun InviteDetailsScreen(state: XbClientUiState, viewModel: XbClientViewModel) {
    val context = LocalContext.current
    if (state.inviteForce || state.inviteCommissionRate > 0) {
        Section(stringResource(R.string.section_invite)) {
            Panel {
                Text(stringResource(R.string.invite_aff_rate, state.inviteCommissionRate), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.invite_commission_account, formatMoney(state.inviteCommissionBalance, state.currencySymbol, state.currencyUnit)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                if (state.invites.isEmpty()) {
                    Text(stringResource(id = if (state.invitesLoading) R.string.invite_loading else R.string.invite_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val copiedText = stringResource(R.string.invite_code_copied)
                    for ((index, invite) in state.invites.withIndex()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text(invite.code, style = MaterialTheme.typography.titleLarge)
                                Text(stringResource(id = if (invite.status == 0) R.string.invite_available else R.string.invite_used), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(
                                onClick = {
                                    context.getSystemService(ClipboardManager::class.java)
                                        .setPrimaryClip(ClipData.newPlainText("invite", invite.code))
                                    Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
                                }
                            ) { Text(stringResource(R.string.invite_copy)) }
                        }
                        if (index != state.invites.lastIndex) {
                            HorizontalDivider(Modifier.padding(vertical = 10.dp))
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = viewModel::generateInvite,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors()
                ) {
                    Text(stringResource(R.string.action_generate_invite))
                }
            }
        }
    }
    Section(stringResource(R.string.page_invite_details)) {
        Panel {
            Text(stringResource(R.string.invite_details_count, state.commissionTotal), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            when {
                state.commissionLogsLoading -> Text(stringResource(R.string.invite_details_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
                state.commissionLogs.isEmpty() -> Text(stringResource(R.string.invite_details_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> {
                    for ((index, log) in state.commissionLogs.withIndex()) {
                        Text(stringResource(R.string.invite_details_order, log.tradeNo), style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(
                                R.string.invite_details_amounts,
                                formatMoney(log.orderAmount, state.currencySymbol, state.currencyUnit),
                                formatMoney(log.getAmount, state.currencySymbol, state.currencyUnit)
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val time = formatUnixTime(log.createdAt)
                        if (time.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(time, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (index != state.commissionLogs.lastIndex) {
                            HorizontalDivider(Modifier.padding(vertical = 12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrafficLogsScreen(state: XbClientUiState) {
    Section(stringResource(R.string.page_traffic_logs)) {
        Panel {
            when {
                state.trafficLogsLoading -> Text(stringResource(R.string.traffic_logs_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
                state.trafficLogs.isEmpty() -> Text(stringResource(R.string.traffic_logs_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> {
                    for ((index, log) in state.trafficLogs.withIndex()) {
                        val total = log.upload + log.download
                        Text(formatUnixTime(log.recordAt), style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(
                                R.string.traffic_logs_up_down,
                                formatNetoBytes(log.upload),
                                formatNetoBytes(log.download)
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            stringResource(
                                R.string.traffic_logs_total_rate,
                                formatNetoBytes(total),
                                String.format(Locale.US, "%.2f", log.serverRate)
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (index != state.trafficLogs.lastIndex) {
                            HorizontalDivider(Modifier.padding(vertical = 12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TicketsScreen(state: XbClientUiState, viewModel: XbClientViewModel) {
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var level by rememberSaveable { mutableStateOf(0) }
    val levels = listOf(0, 1, 2)
    Section(stringResource(R.string.section_new_ticket)) {
        Panel {
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text(stringResource(R.string.ticket_subject), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            NetoDropdownPreference(
                title = stringResource(R.string.ticket_level),
                items = levels.map { ticketLevelText(it) },
                selectedIndex = level,
                onSelectedIndexChange = { level = it }
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text(stringResource(R.string.ticket_message), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { viewModel.createTicket(subject, level, message) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors()
            ) {
                Text(stringResource(R.string.ticket_submit))
            }
        }
    }
    Section(stringResource(R.string.section_my_tickets)) {
        NetoCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            when {
                state.ticketsLoading -> Text(stringResource(R.string.ticket_loading), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                state.tickets.isEmpty() -> Text(stringResource(R.string.ticket_empty), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                else -> {
                    for (ticket in state.tickets) {
                        NetoArrowPreference(
                            title = ticket.subject,
                            summary = "${ticketStatusText(ticket.status)} · ${ticketReplyStatusText(ticket.replyStatus)} · ${ticketLevelText(ticket.level)} · ${formatUnixTime(ticket.updatedAt)}",
                            onClick = { viewModel.openTicket(ticket.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TicketDetailScreen(state: XbClientUiState, viewModel: XbClientViewModel) {
    val ticket = state.selectedTicket
    var reply by rememberSaveable(ticket?.id) { mutableStateOf("") }
    Section(stringResource(R.string.page_ticket_detail)) {
        Panel {
            if (ticket == null) {
                Text(
                    stringResource(id = if (state.ticketDetailLoading) R.string.ticket_loading else R.string.ticket_not_selected),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(ticket.subject, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    "${ticketStatusText(ticket.status)} · ${ticketReplyStatusText(ticket.replyStatus)} · ${ticketLevelText(ticket.level)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val time = formatUnixTime(ticket.updatedAt)
                if (time.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(time, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    Section(stringResource(R.string.section_ticket_messages)) {
        Panel {
            when {
                state.ticketDetailLoading -> Text(stringResource(R.string.ticket_messages_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
                state.ticketMessages.isEmpty() -> Text(stringResource(R.string.ticket_messages_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> {
                    for (message in state.ticketMessages) {
                        Row(
                            horizontalArrangement = if (message.isMe) Arrangement.End else Arrangement.Start,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            NetoCard(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (message.isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                ),
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.fillMaxWidth(0.86f)
                            ) {
                                Text(message.message)
                                val time = formatUnixTime(message.createdAt)
                                if (time.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(time, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }
    if (ticket != null && ticket.status == 0) {
        Section(stringResource(R.string.section_ticket_reply)) {
            Panel {
                OutlinedTextField(
                    value = reply,
                    onValueChange = { reply = it },
                    label = { Text(stringResource(R.string.ticket_reply_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.replyTicket(reply) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors()
                ) {
                    Text(stringResource(R.string.ticket_reply_submit))
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = viewModel::closeTicket, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.ticket_close))
                }
            }
        }
    }
}

@Composable
fun GiftCardsScreen(state: XbClientUiState, viewModel: XbClientViewModel) {
    var code by rememberSaveable { mutableStateOf("") }
    Section(stringResource(R.string.page_gift_cards)) {
        Panel {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text(stringResource(R.string.gift_code), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { viewModel.checkGiftCard(code) },
                    enabled = !state.giftCardChecking,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(id = if (state.giftCardChecking) R.string.gift_checking else R.string.gift_check))
                }
                Button(
                    onClick = { viewModel.redeemGiftCard(code) },
                    enabled = !state.giftCardRedeeming,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors()
                ) {
                    Text(stringResource(id = if (state.giftCardRedeeming) R.string.gift_redeeming else R.string.gift_redeem))
                }
            }
            val preview = state.giftCardPreview
            if (preview != null) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                Text(preview.templateName, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${preview.typeName} · ${preview.statusName}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Text(preview.rewardText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!preview.canRedeem) {
                    Spacer(Modifier.height(6.dp))
                    Text(preview.reason, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    Section(stringResource(R.string.section_gift_history)) {
        Panel {
            when {
                state.giftCardHistoryLoading -> Text(stringResource(R.string.gift_history_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
                state.giftCardHistory.isEmpty() -> Text(stringResource(R.string.gift_history_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> {
                    for ((index, item) in state.giftCardHistory.withIndex()) {
                        Text(item.templateName, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            listOf(item.code, item.typeName).filter { it.isNotEmpty() }.joinToString(" · "),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(item.rewardsText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (item.inviteRewardsText.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(stringResource(R.string.gift_invite_reward, item.inviteRewardsText), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (item.multiplierApplied != 1.0) {
                            Spacer(Modifier.height(2.dp))
                            Text(stringResource(R.string.gift_multiplier, String.format(Locale.US, "%.2f", item.multiplierApplied)), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (item.createdAt.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(item.createdAt, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (index != state.giftCardHistory.lastIndex) {
                            HorizontalDivider(Modifier.padding(vertical = 12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountSecurityScreen(state: XbClientUiState, viewModel: XbClientViewModel) {
    var oldPassword by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    Section(stringResource(R.string.section_change_password)) {
        Panel {
            OutlinedTextField(
                value = oldPassword,
                onValueChange = { oldPassword = it },
                label = { Text(stringResource(R.string.password_old), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = { Text(stringResource(R.string.password_new), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text(stringResource(R.string.password_confirm), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { viewModel.changePassword(oldPassword, newPassword, confirmPassword) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors()
            ) {
                Text(stringResource(R.string.password_save))
            }
        }
    }
    if (state.oauthProviders.isNotEmpty()) {
        Section(stringResource(R.string.section_oauth_bindings)) {
            Panel {
                if (state.oauthBindingsLoading) {
                    Text(stringResource(R.string.oauth_bindings_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    for ((index, provider) in state.oauthProviders.withIndex()) {
                        val binding = state.oauthBindings.firstOrNull { it.driver == provider.driver }
                        val bound = binding?.bound == true
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text(provider.label, style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    if (bound) binding?.identity?.ifEmpty { stringResource(R.string.oauth_bound) } ?: stringResource(R.string.oauth_bound) else stringResource(R.string.oauth_unbound),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (bound) {
                                Button(onClick = { viewModel.unbindOAuth(provider.driver) }) {
                                    Text(stringResource(R.string.oauth_unbind))
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.bindOAuth(provider.driver) },
                                    colors = ButtonDefaults.buttonColors()
                                ) {
                                    Text(stringResource(R.string.oauth_bind))
                                }
                            }
                        }
                        if (index != state.oauthProviders.lastIndex) {
                            HorizontalDivider(Modifier.padding(vertical = 10.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.refreshOAuthBindings(force = true, showLoading = true, showErrors = true) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.oauth_refresh_bindings))
                    }
                }
            }
        }
    }
}
