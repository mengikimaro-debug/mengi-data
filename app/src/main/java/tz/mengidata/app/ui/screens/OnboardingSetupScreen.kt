package tz.mengidata.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tz.mengidata.app.R
import tz.mengidata.app.i18n.tr
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.components.LuxuryOptionPill
import tz.mengidata.app.ui.components.MengiCard
import tz.mengidata.app.ui.components.MengiMotion
import tz.mengidata.app.ui.components.OneUiFieldShape
import tz.mengidata.app.ui.components.PremiumReveal
import tz.mengidata.app.ui.components.StatusPill
import tz.mengidata.app.ui.components.luxuryPressScale
import tz.mengidata.app.ui.components.luxurySpecularTopEdge
import tz.mengidata.app.ui.components.oneUiTextFieldColors
import tz.mengidata.app.ui.theme.LocalMengiColors
import tz.mengidata.app.viewmodel.MengiViewModel

@Composable
fun OnboardingSetupScreen(
    viewModel: MengiViewModel,
    onSetupCompleted: () -> Unit
) {
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val language by viewModel.language.collectAsStateWithLifecycle()
    val currentSettings by viewModel.settings.collectAsStateWithLifecycle()

    var businessName by remember { mutableStateOf(currentSettings.businessName) }
    var ownerName by remember { mutableStateOf(currentSettings.ownerName) }
    var currency by remember { mutableStateOf(currentSettings.currency.ifBlank { "TZS" }) }
    var step by remember { mutableIntStateOf(1) }

    val scrollState = rememberScrollState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PremiumReveal(delayMillis = 0) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(188.dp)
                            .luxurySpecularTopEdge(
                                cornerRadius = 26.dp,
                                highlightAlpha = if (colors.isDark) 0.14f else 0.40f
                            ),
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        shadowElevation = if (colors.isDark) 3.dp else 5.dp
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_onboarding),
                            contentDescription = tr(language, "Picha ya kuanza", "Onboarding Illustration"),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                PremiumReveal(delayMillis = 45) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = tr(language, "Hatua $step / 2", "Step $step / 2"),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "VaultLedger",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (step == 1) {
                                tr(language, "Taarifa za Biashara Yako", "Your Business Workspace")
                            } else {
                                tr(language, "Sarafu Kuu ya Kumbukumbu", "Primary Ledger Currency")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                PremiumReveal(delayMillis = 90) {
                    MengiCard(contentPadding = 18.dp) {
                        AnimatedContent(
                            targetState = step,
                            transitionSpec = { MengiMotion.luxuryTabContentTransform(perf.animationScale) },
                            label = "onboarding_step_content"
                        ) { currentStep ->
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                if (currentStep == 1) {
                                    OutlinedTextField(
                                        value = businessName,
                                        onValueChange = { businessName = it },
                                        label = { Text(tr(language, "Jina la Biashara", "Business Name")) },
                                        singleLine = true,
                                        shape = OneUiFieldShape,
                                        colors = oneUiTextFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_business_name_input")
                                    )

                                    OutlinedTextField(
                                        value = ownerName,
                                        onValueChange = { ownerName = it },
                                        label = { Text(tr(language, "Jina la Mmiliki", "Owner Name")) },
                                        singleLine = true,
                                        shape = OneUiFieldShape,
                                        colors = oneUiTextFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_owner_name_input")
                                    )

                                    Spacer(Modifier.height(4.dp))

                                    val continueInteraction = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = { step = 2 },
                                        interactionSource = continueInteraction,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .luxuryPressScale(continueInteraction)
                                            .testTag("onboarding_continue_btn")
                                    ) {
                                        Text(
                                            text = tr(language, "Endelea →", "Continue →"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    Text(
                                        text = tr(language, "Chagua Sarafu Kuu", "Choose Primary Currency"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf("TZS", "USD", "EUR", "KES").forEach { cur ->
                                            LuxuryOptionPill(
                                                label = cur,
                                                selected = currency == cur,
                                                onClick = { currency = cur },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("onboarding_currency_$cur")
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val backInteraction = remember { MutableInteractionSource() }
                                        val finishInteraction = remember { MutableInteractionSource() }
                                        OutlinedButton(
                                            onClick = { step = 1 },
                                            interactionSource = backInteraction,
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, colors.cardBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(50.dp)
                                                .luxuryPressScale(backInteraction)
                                                .testTag("onboarding_back_btn")
                                        ) {
                                            Text(
                                                text = tr(language, "← Rudi", "← Back"),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        Button(
                                            onClick = {
                                                val latest = viewModel.settings.value
                                                viewModel.saveBusinessSettings(
                                                    latest.copy(
                                                        businessName = businessName.ifBlank { latest.businessName },
                                                        ownerName = ownerName.ifBlank { latest.ownerName },
                                                        currency = currency
                                                    )
                                                )
                                                onSetupCompleted()
                                            },
                                            interactionSource = finishInteraction,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .height(50.dp)
                                                .luxuryPressScale(finishInteraction)
                                                .testTag("onboarding_finish_btn")
                                        ) {
                                            Text(
                                                text = tr(language, "Kamilisha ✓", "Finish Setup ✓"),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
