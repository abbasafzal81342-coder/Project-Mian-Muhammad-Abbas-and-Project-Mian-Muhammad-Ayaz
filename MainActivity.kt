package com.airroguard.app

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Report
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.location.LocationServices
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RoadIssue(
    val type: String,
    val severity: String,
    val location: String,
    val status: String = "Pending verification"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RoadGuardApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoadGuardApp() {
    var selectedTab by remember { mutableStateOf("Dashboard") }
    var isUrdu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val detector = remember { RoadDamageDetector(context) }
    DisposableEffect(detector) { onDispose { detector.close() } }

    val sampleIssues = remember {
        listOf(
            RoadIssue("Pothole / گڑھا", "Unverified", "Awaiting GPS capture"),
            RoadIssue("Road crack / سڑک میں دراڑ", "Unverified", "Awaiting GPS capture")
        )
    }

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("AI RoadGuard")
                            Text(
                                if (isUrdu) "سڑکوں کی نگرانی کا نظام" else "Road damage monitoring",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    },
                    actions = {
                        TextButton(onClick = { isUrdu = !isUrdu }) {
                            Text(if (isUrdu) "English" else "اردو")
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    listOf("Dashboard", "Scan", "Reports").forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = {
                                when (tab) {
                                    "Scan" -> Icon(Icons.Default.CameraAlt, contentDescription = null)
                                    "Reports" -> Icon(Icons.Default.Report, contentDescription = null)
                                    else -> Icon(Icons.Default.Map, contentDescription = null)
                                }
                            },
                            label = {
                                Text(
                                    when (tab) {
                                        "Scan" -> if (isUrdu) "اسکین" else "Scan"
                                        "Reports" -> if (isUrdu) "رپورٹس" else "Reports"
                                        else -> if (isUrdu) "ڈیش بورڈ" else "Dashboard"
                                    }
                                )
                            }
                        )
                    }
                }
            }
        ) { padding ->
            when (selectedTab) {
                "Scan" -> ScanScreen(
                    modifier = Modifier.padding(padding),
                    isUrdu = isUrdu,
                    detector = detector
                )
                "Reports" -> ReportsScreen(sampleIssues, Modifier.padding(padding), isUrdu)
                else -> DashboardScreen(
                    onScan = { selectedTab = "Scan" },
                    issues = sampleIssues,
                    modifier = Modifier.padding(padding),
                    isUrdu = isUrdu,
                    modelStatus = detector.status()
                )
            }
        }
    }
}

@Composable
fun DashboardScreen(
    onScan: () -> Unit,
    issues: List<RoadIssue>,
    modifier: Modifier = Modifier,
    isUrdu: Boolean,
    modelStatus: DetectionResult
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                if (isUrdu) "سڑک کی حالت کا جائزہ" else "Road condition overview",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                if (isUrdu) "تصویر لیں، مقام ریکارڈ کریں اور سڑک کے نقصان کی رپورٹ بنائیں۔"
                else "Capture road evidence, record GPS and prepare damage reports.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(if (isUrdu) "رپورٹس" else "Reports", "02", Modifier.weight(1f))
                MetricCard(if (isUrdu) "تصدیق شدہ" else "Verified", "00", Modifier.weight(1f))
                MetricCard(if (isUrdu) "زیرِ جائزہ" else "Pending", "02", Modifier.weight(1f))
            }
        }
        item {
            Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isUrdu) "روڈ اسکین شروع کریں" else "Start road scan")
            }
        }
        item {
            val message = when (modelStatus) {
                is DetectionResult.Unavailable -> modelStatus.message
                is DetectionResult.Ready -> modelStatus.message
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(if (isUrdu) "AI ماڈل کی حالت" else "AI model status", style = MaterialTheme.typography.titleSmall)
                    Text(message, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { Text(if (isUrdu) "حالیہ رپورٹس" else "Recent reports", style = MaterialTheme.typography.titleMedium) }
        items(issues) { IssueCard(it) }
        item {
            Text(
                if (isUrdu) "نمونہ رپورٹس صرف ڈیزائن کے لیے ہیں؛ حقیقی AI نتیجہ ماڈل کی تنصیب اور جانچ کے بعد دکھایا جائے گا۔"
                else "Sample entries are placeholders. No AI detection is claimed until a trained model is installed and validated.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun ScanScreen(
    modifier: Modifier = Modifier,
    isUrdu: Boolean,
    detector: RoadDamageDetector
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var status by remember { mutableStateOf(if (isUrdu) "کیمرے کی اجازت درکار ہے۔" else "Camera permission is required.") }
    var gpsText by remember { mutableStateOf(if (isUrdu) "مقام ابھی حاصل نہیں ہوا" else "Location not captured yet") }
    var selectedImage by remember { mutableStateOf<Uri?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        cameraGranted = result[Manifest.permission.CAMERA] == true
        locationGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        status = if (cameraGranted) {
            if (isUrdu) "کیمرہ تیار ہے۔" else "Camera permission granted."
        } else {
            if (isUrdu) "کیمرے کی اجازت نہیں ملی۔" else "Camera permission denied."
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedImage = uri
        if (uri != null) {
            status = detector.status().let {
                when (it) {
                    is DetectionResult.Unavailable -> it.message
                    is DetectionResult.Ready -> it.message
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!cameraGranted || !locationGranted) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Column(
        modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(if (isUrdu) "روڈ اسکین" else "Road scanning", style = MaterialTheme.typography.headlineSmall)
        Text(
            if (isUrdu) "محفوظ طریقے سے گاڑی روک کر تصویر لیں۔ ڈرائیونگ کے دوران فون استعمال نہ کریں۔"
            else "Use the phone only when safely stopped. Do not operate it while driving.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )

        if (cameraGranted) {
            CameraPreview(
                lifecycleOwner = lifecycleOwner,
                onCaptureReady = { imageCapture = it },
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
        } else {
            Card(Modifier.fillMaxWidth().weight(1f)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(if (isUrdu) "کیمرے کی اجازت دیں" else "Grant camera permission to show preview")
                }
            }
        }

        Text(gpsText, style = MaterialTheme.typography.bodySmall)
        Text(status, style = MaterialTheme.typography.bodySmall)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val capture = imageCapture
                    if (capture == null) {
                        status = if (isUrdu) "کیمرہ ابھی تیار نہیں" else "Camera is not ready yet"
                    } else {
                        val photoFile = File(
                            context.cacheDir,
                            "roadguard_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
                        )
                        val output = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                        capture.takePicture(
                            output,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                                    status = if (isUrdu) "تصویر محفوظ ہوگئی: ${photoFile.name}" else "Photo saved: ${photoFile.name}"
                                    if (locationGranted) {
                                        val client = LocationServices.getFusedLocationProviderClient(context)
                                        try {
                                            client.lastLocation.addOnSuccessListener { loc ->
                                                gpsText = if (loc != null) {
                                                    "GPS: ${loc.latitude}, ${loc.longitude}"
                                                } else if (isUrdu) {
                                                    "موجودہ GPS مقام دستیاب نہیں؛ مقام کی اجازت اور GPS چیک کریں۔"
                                                } else {
                                                    "Last GPS location unavailable. Check location permission and device GPS."
                                                }
                                            }.addOnFailureListener {
                                                gpsText = if (isUrdu) "GPS حاصل نہیں ہوسکا۔" else "Could not retrieve GPS location."
                                            }
                                        } catch (_: SecurityException) {
                                            gpsText = if (isUrdu) "GPS اجازت نہیں ہے۔" else "GPS permission missing."
                                        }
                                    } else {
                                        gpsText = if (isUrdu) "مقام کے لیے GPS اجازت درکار ہے۔" else "Grant location permission to attach GPS."
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    status = if (isUrdu) "تصویر محفوظ نہیں ہوسکی: ${exception.message}" else "Capture failed: ${exception.message}"
                                }
                            }
                        )
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text(if (isUrdu) "تصویر لیں" else "Capture photo") }

            OutlinedButton(
                onClick = { imagePicker.launch("image/*") },
                modifier = Modifier.weight(1f)
            ) { Text(if (isUrdu) "تصویر منتخب کریں" else "Choose photo") }
        }
    }
}

@Composable
fun CameraPreview(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onCaptureReady: (ImageCapture) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val capture = ImageCapture.Builder().build()
                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        capture
                    )
                    onCaptureReady(capture)
                } catch (_: Exception) {
                    Toast.makeText(ctx, "Unable to start camera", Toast.LENGTH_SHORT).show()
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}

@Composable
fun ReportsScreen(issues: List<RoadIssue>, modifier: Modifier = Modifier, isUrdu: Boolean) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                if (isUrdu) "سڑک کے نقصان کی رپورٹس" else "Road damage reports",
                style = MaterialTheme.typography.headlineSmall
            )
        }
        items(issues) { IssueCard(it) }
    }
}

@Composable
fun IssueCard(issue: RoadIssue) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(issue.type, style = MaterialTheme.typography.titleMedium)
            Text("Severity: ${issue.severity}")
            Text("Location: ${issue.location}", style = MaterialTheme.typography.bodySmall)
            AssistChip(onClick = {}, label = { Text(issue.status) })
        }
    }
}
