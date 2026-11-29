package com.skray9403.airgridpitlane

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.skray9403.airgridpitlane.data.AirQualityRepository
import com.skray9403.airgridpitlane.security.SecretStore
import com.skray9403.airgridpitlane.widget.WidgetCatalog
import com.skray9403.airgridpitlane.worker.RefreshWorker

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RefreshWorker.schedule(this)
        RefreshWorker.enqueue(this)
        setContent {
            val dark = isSystemInDarkTheme()
            val colors = if (android.os.Build.VERSION.SDK_INT >= 31) {
                if (dark) androidx.compose.material3.dynamicDarkColorScheme(this)
                else androidx.compose.material3.dynamicLightColorScheme(this)
            } else {
                MaterialTheme.colorScheme
            }
            MaterialTheme(colorScheme = colors) { AirGridHome() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AirGridHome() {
    val context = LocalContext.current
    var iqair by remember { mutableStateOf(SecretStore.get(context, "iqair")) }
    var waqi by remember { mutableStateOf(SecretStore.get(context, "waqi")) }
    var openaq by remember { mutableStateOf(SecretStore.get(context, "openaq")) }
    val widgetGroups = remember { WidgetCatalog.definitions.groupBy { it.category } }

    androidx.compose.material3.Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AirGrid · Pitlane", fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    "Your widgets",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Four native widgets, with layouts that adapt as you resize them on the home screen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            widgetGroups.forEach { (category, definitions) ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        category,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    definitions.forEach { definition ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Text(
                                    definition.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    definition.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                definition.variants.forEach { variant ->
                                    Text(
                                        "${variant.footprint}  ·  ${variant.layout}",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        variant.shapes.joinToString("  ·  ") {
                                            it.name.lowercase().replace('_', ' ')
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Air-quality data sources",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Add your own provider credentials. Keys are encrypted on this device with Android Keystore and are not included in the app source.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = iqair,
                        onValueChange = { iqair = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("IQAir API key") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    OutlinedTextField(
                        value = waqi,
                        onValueChange = { waqi = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("World Air Quality Index token") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    OutlinedTextField(
                        value = openaq,
                        onValueChange = { openaq = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("OpenAQ API key") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    Button(
                        onClick = {
                            SecretStore.put(context, "iqair", iqair.trim())
                            SecretStore.put(context, "waqi", waqi.trim())
                            SecretStore.put(context, "openaq", openaq.trim())
                            RefreshWorker.enqueue(context)
                            Toast.makeText(
                                context,
                                "Credentials saved. Refresh queued.",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save keys and refresh")
                    }
                    Text(
                        "IQAir and Open-Meteo provide US AQI values. WAQI is shown with its published AQI. OpenAQ is shown as PM2.5 concentration (µg/m³), not as an AQI score.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Delhi NCR coverage",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("Delhi · Gurugram · Faridabad")
                    val configured = AirQualityRepository.configured(context)
                    Text(
                        "Configured: ${configured.filterValues { it }.keys.joinToString().ifBlank { "No sources yet" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Schedule data",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Formula 1 race and session schedules are fetched from the Jolpica F1 API and converted to your device's local time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { RefreshWorker.enqueue(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Refresh all widgets")
                    }
                }
            }

            Text(
                "Source note: the app does not call official government AQI portals. Open-Meteo/CAMS model output is attributed separately. Provider coverage and station availability vary by location.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}
