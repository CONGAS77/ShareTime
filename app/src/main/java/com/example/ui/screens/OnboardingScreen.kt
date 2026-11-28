package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ProfileEntity

@Composable
fun OnboardingScreen(
    profile: ProfileEntity?,
    onComplete: (displayName: String, city: String, bio: String, offered: String, wanted: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var displayName by remember(profile?.id) { mutableStateOf(profile?.displayName.orEmpty()) }
    var city by remember(profile?.id) { mutableStateOf(profile?.city.orEmpty()) }
    var bio by remember(profile?.id) { mutableStateOf(profile?.bio.orEmpty()) }
    var offered by remember(profile?.id) { mutableStateOf(profile?.offeredSkillsCsv.orEmpty()) }
    var wanted by remember(profile?.id) { mutableStateOf(profile?.wantedSkillsCsv.orEmpty()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Set Up Your Skill Profile",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Tell neighbors what you love sharing and what you'd like to learn so Smart Matching can find your best exchanges.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "60 welcome credits are ready in your wallet!",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input")
                    )

                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City / Neighborhood") },
                        placeholder = { Text("e.g. Portland") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_city_input")
                    )

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Short Bio") },
                        placeholder = { Text("A sentence about your background & interests") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_bio_input")
                    )

                    OutlinedTextField(
                        value = offered,
                        onValueChange = { offered = it },
                        label = { Text("Skills You Offer (comma-separated)") },
                        placeholder = { Text("e.g. Guitar, Python, Cooking") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_offered_input")
                    )

                    OutlinedTextField(
                        value = wanted,
                        onValueChange = { wanted = it },
                        label = { Text("Skills You Want (comma-separated)") },
                        placeholder = { Text("e.g. Spanish, Bike Repair, Photography") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_wanted_input")
                    )
                }
            }

            Button(
                onClick = { onComplete(displayName, city, bio, offered, wanted) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onboarding_complete_button")
            ) {
                Text("Start Exchanging Time")
            }
        }
    }
}
