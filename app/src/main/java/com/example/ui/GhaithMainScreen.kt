package com.example.ui

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GhaithMainScreen(viewModel: GhaithViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isTablet = configuration.screenWidthDp >= 600

    // Design parameters & states
    var textInput by remember { mutableStateOf("عيد مبارك\nوكل عام وأنتم بخير") }
    var selectedFontIndex by remember { mutableStateOf(0) }
    var selectedGradientPreset by remember { mutableStateOf(0) } // 0: Royal Gold, 1: Rose Gold, 2: Emerald Forest, 3: Platinum Silver
    var sizePx by remember { mutableStateOf(160f) }
    var depthPx by remember { mutableStateOf(16f) }
    var rotationDeg by remember { mutableStateOf(0f) }
    var glowIntensity by remember { mutableStateOf(12f) }
    var glowColor by remember { mutableStateOf(Color(0xFFFFD700)) }
    var extrusionAngle by remember { mutableStateOf(135f) } // Default 135 degrees (bottom-right shadow projection)

    // Position of Calligraphy (offset from center)
    var textOffsetX by remember { mutableStateOf(0f) }
    var textOffsetY by remember { mutableStateOf(0f) }

    // Background selection states
    // 0 = Gradient Default, 1 = Premium Emerald Template, 2 = Premium Cosmic Template, 3 = Custom Gallery Upload
    var backgroundType by remember { mutableStateOf(1) } 
    var customImageUri by remember { mutableStateOf<Uri?>(null) }
    var customImageBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Status / processing states
    var isSaving by remember { mutableStateOf(false) }
    var lastSavedUri by remember { mutableStateOf<Uri?>(null) }

    // Resolved Drawables to utilize
    val emeraldResId = R.drawable.img_luxury_emerald_gold_1781726455812
    val cosmicResId = R.drawable.img_luxury_cosmic_gold_1781726471300

    // Safely load local template bitmaps in a cached manner
    val emeraldBitmap = remember {
        try { BitmapFactory.decodeResource(context.resources, emeraldResId) } catch (e: Exception) { null }
    }
    val cosmicBitmap = remember {
        try { BitmapFactory.decodeResource(context.resources, cosmicResId) } catch (e: Exception) { null }
    }

    // Load custom gallery image in coroutine when changed
    LaunchedEffect(customImageUri) {
        customImageUri?.let { uri ->
            withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri).use { stream ->
                        customImageBitmap = BitmapFactory.decodeStream(stream)
                    }
                } catch (e: Exception) {
                    launch(Dispatchers.Main) {
                        Toast.makeText(context, "فشل تحميل الصورة المخصصة", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // Active background image bitmap
    val activeBackgroundBitmap = when (backgroundType) {
        1 -> emeraldBitmap
        2 -> cosmicBitmap
        3 -> customImageBitmap
        else -> null
    }

    // Gallery Picker launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            customImageUri = uri
            backgroundType = 3
        }
    }

    var currentTab by remember { mutableStateOf("home") }

    // Root obsidian scaffold
    Scaffold(
        bottomBar = {
            GhaithBottomNav(currentTab = currentTab, onTabSelected = { currentTab = it })
        },
        containerColor = Color.Transparent,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F1115))
            .glassmorphicBackground()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (currentTab == "jobs") {
                JobsDashboardScreen(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize(),
                    initialTitle = textInput
                )
            } else {
                if (isTablet) {
                    // Tablet Landscape Splitted Layout
                    Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left Side: Interactive Canvas Preview (Weight 1.2)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1.2f)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CanvasPreviewCard(
                            text = textInput,
                            fontIndex = selectedFontIndex,
                            fontSize = sizePx,
                            textX = textOffsetX,
                            textY = textOffsetY,
                            depth = depthPx,
                            rotation = rotationDeg,
                            extrusionAngle = extrusionAngle,
                            gradientPreset = selectedGradientPreset,
                            glowIntensity = glowIntensity,
                            glowColor = glowColor,
                            backgroundImage = activeBackgroundBitmap,
                            isSaving = isSaving,
                            onPositionReset = {
                                textOffsetX = 0f
                                textOffsetY = 0f
                                sizePx = 160f
                                depthPx = 16f
                                rotationDeg = 0f
                                extrusionAngle = 135f
                            },
                            onPositionChange = { dx, dy ->
                                textOffsetX += dx
                                textOffsetY += dy
                            }
                        )
                    }

                    // Right Side: Scrollable Controls Panel (Weight 1f)
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f)
                            .background(Color(0x350F1115))
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(0.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        TopHeaderSection()

                        StudioControls(
                            textInput = textInput,
                            onTextChange = { textInput = it },
                            selectedFontIndex = selectedFontIndex,
                            onFontSelect = { selectedFontIndex = it },
                            selectedGradientPreset = selectedGradientPreset,
                            onGradientSelect = { selectedGradientPreset = it },
                            backgroundType = backgroundType,
                            onBackgroundSelect = { type ->
                                if (type == 3) {
                                    galleryLauncher.launch("image/*")
                                } else {
                                    backgroundType = type
                                }
                            },
                            sizePx = sizePx,
                            onSizeChange = { sizePx = it },
                            depthPx = depthPx,
                            onDepthChange = { depthPx = it },
                            rotationDeg = rotationDeg,
                            onRotationChange = { rotationDeg = it },
                            glowIntensity = glowIntensity,
                            onGlowIntensityChange = { glowIntensity = it },
                            glowColor = glowColor,
                            onGlowColorChange = { glowColor = it },
                            extrusionAngle = extrusionAngle,
                            onExtrusionAngleChange = { extrusionAngle = it },
                            onExport = {
                                scope.launch {
                                    exportCanvasToPNGAndAlert(
                                        context = context,
                                        text = textInput,
                                        fontIndex = selectedFontIndex,
                                        fontSize = sizePx * 1.5f, // upscale for high res save
                                        textX = textOffsetX * 1.5f,
                                        textY = textOffsetY * 1.5f,
                                        depth = depthPx * 1.5f,
                                        rotation = rotationDeg,
                                        extrusionAngle = extrusionAngle,
                                        gradientPreset = selectedGradientPreset,
                                        glowIntensity = glowIntensity * 1.5f,
                                        glowColor = glowColor,
                                        backgroundImage = activeBackgroundBitmap,
                                        setSaving = { isSaving = it },
                                        setSavedUri = { lastSavedUri = it }
                                    )
                                }
                            },
                            onShare = {
                                lastSavedUri?.let { uri ->
                                    shareDesign(context, uri)
                                } ?: scope.launch {
                                    // Auto save & share
                                    exportCanvasToPNG(
                                        context = context,
                                        text = textInput,
                                        fontIndex = selectedFontIndex,
                                        fontSize = sizePx * 1.5f,
                                        textX = textOffsetX * 1.5f,
                                        textY = textOffsetY * 1.5f,
                                        depth = depthPx * 1.5f,
                                        rotation = rotationDeg,
                                        extrusionAngle = extrusionAngle,
                                        gradientPreset = selectedGradientPreset,
                                        glowIntensity = glowIntensity * 1.5f,
                                        glowColor = glowColor,
                                        backgroundImage = activeBackgroundBitmap,
                                        setSaving = { isSaving = it }
                                    )?.let { savedUri ->
                                        lastSavedUri = savedUri
                                        shareDesign(context, savedUri)
                                    }
                                }
                            },
                            lastSavedUri = lastSavedUri,
                            onQueueRender = { currentTab = "jobs" }
                        )
                    }
                }
            } else {
                // Mobile Portrait Layout - Vertically Scrollable with top canvas
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 80.dp)
                ) {
                    TopHeaderSection()

                    // Canvas Container
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CanvasPreviewCard(
                            text = textInput,
                            fontIndex = selectedFontIndex,
                            fontSize = sizePx,
                            textX = textOffsetX,
                            textY = textOffsetY,
                            depth = depthPx,
                            rotation = rotationDeg,
                            extrusionAngle = extrusionAngle,
                            gradientPreset = selectedGradientPreset,
                            glowIntensity = glowIntensity,
                            glowColor = glowColor,
                            backgroundImage = activeBackgroundBitmap,
                            isSaving = isSaving,
                            onPositionReset = {
                                textOffsetX = 0f
                                textOffsetY = 0f
                                sizePx = 140f
                                depthPx = 14f
                                rotationDeg = 0f
                                extrusionAngle = 135f
                            },
                            onPositionChange = { dx, dy ->
                                textOffsetX += dx
                                textOffsetY += dy
                            }
                        )
                    }

                    // Lower Controls Board
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        StudioControls(
                            textInput = textInput,
                            onTextChange = { textInput = it },
                            selectedFontIndex = selectedFontIndex,
                            onFontSelect = { selectedFontIndex = it },
                            selectedGradientPreset = selectedGradientPreset,
                            onGradientSelect = { selectedGradientPreset = it },
                            backgroundType = backgroundType,
                            onBackgroundSelect = { type ->
                                if (type == 3) {
                                    galleryLauncher.launch("image/*")
                                } else {
                                    backgroundType = type
                                }
                            },
                            sizePx = sizePx,
                            onSizeChange = { sizePx = it },
                            depthPx = depthPx,
                            onDepthChange = { depthPx = it },
                            rotationDeg = rotationDeg,
                            onRotationChange = { rotationDeg = it },
                            glowIntensity = glowIntensity,
                            onGlowIntensityChange = { glowIntensity = it },
                            glowColor = glowColor,
                            onGlowColorChange = { glowColor = it },
                            extrusionAngle = extrusionAngle,
                            onExtrusionAngleChange = { extrusionAngle = it },
                            onExport = {
                                scope.launch {
                                    exportCanvasToPNGAndAlert(
                                        context = context,
                                        text = textInput,
                                        fontIndex = selectedFontIndex,
                                        fontSize = sizePx * 1.5f,
                                        textX = textOffsetX * 1.5f,
                                        textY = textOffsetY * 1.5f,
                                        depth = depthPx * 1.5f,
                                        rotation = rotationDeg,
                                        extrusionAngle = extrusionAngle,
                                        gradientPreset = selectedGradientPreset,
                                        glowIntensity = glowIntensity * 1.5f,
                                        glowColor = glowColor,
                                        backgroundImage = activeBackgroundBitmap,
                                        setSaving = { isSaving = it },
                                        setSavedUri = { lastSavedUri = it }
                                    )
                                }
                            },
                            onShare = {
                                lastSavedUri?.let { uri ->
                                    shareDesign(context, uri)
                                } ?: scope.launch {
                                    exportCanvasToPNG(
                                        context = context,
                                        text = textInput,
                                        fontIndex = selectedFontIndex,
                                        fontSize = sizePx * 1.5f,
                                        textX = textOffsetX * 1.5f,
                                        textY = textOffsetY * 1.5f,
                                        depth = depthPx * 1.5f,
                                        rotation = rotationDeg,
                                        extrusionAngle = extrusionAngle,
                                        gradientPreset = selectedGradientPreset,
                                        glowIntensity = glowIntensity * 1.5f,
                                        glowColor = glowColor,
                                        backgroundImage = activeBackgroundBitmap,
                                        setSaving = { isSaving = it }
                                    )?.let { savedUri ->
                                        lastSavedUri = savedUri
                                        shareDesign(context, savedUri)
                                    }
                                }
                            },
                            lastSavedUri = lastSavedUri,
                            onQueueRender = { currentTab = "jobs" }
                        )
                    }
                }
            }
        }
    }
}
}

@Composable
fun TopHeaderSection() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFbf953f), Color(0xFFaa771c))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "غ",
                    color = Color(0xFF0F1115),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp
                )
            }
            Column {
                Text(
                    text = "GLYPH GOLD",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp,
                    color = Color(0xFFE2E2E6)
                )
                Text(
                    text = "EDITION",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 4.sp,
                    color = Color(0xFFD0BCFF)
                )
            }
        }

        Surface(
            color = Color.White.copy(alpha = 0.05f),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFFbf953f).copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.Green)
                )
                Text(
                    text = "3D GOLD SYSTEM",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.Green.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun CanvasPreviewCard(
    text: String,
    fontIndex: Int,
    fontSize: Float,
    textX: Float,
    textY: Float,
    depth: Float,
    rotation: Float,
    extrusionAngle: Float,
    gradientPreset: Int,
    glowIntensity: Float,
    glowColor: Color,
    backgroundImage: Bitmap?,
    isSaving: Boolean,
    onPositionReset: () -> Unit,
    onPositionChange: (Float, Float) -> Unit
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(Color.Black)
            .border(
                BorderStroke(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFbf953f), Color(0xFFfcf6ba), Color(0xFFaa771c))
                    )
                ),
                shape = RoundedCornerShape(26.dp)
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onPositionChange(dragAmount.x, dragAmount.y)
                }
            }
    ) {
        // Core Calligraphy Rendering Area
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            drawIntoCanvas { composeCanvas ->
                val nativeCanvas = composeCanvas.nativeCanvas
                val w = size.width.toInt()
                val h = size.height.toInt()

                draw3DCalligraphy(
                    canvas = nativeCanvas,
                    width = w,
                    height = h,
                    text = text,
                    fontIndex = fontIndex,
                    fontSize = fontSize,
                    textX = textX,
                    textY = textY,
                    depth = depth,
                    rotation = rotation,
                    extrusionAngle = extrusionAngle,
                    gradientPreset = gradientPreset,
                    glowIntensityId = glowIntensity,
                    glowColor = glowColor,
                    backgroundImage = backgroundImage,
                    context = context
                )
            }
        }

        // Overlay Interactive Guidance Badge
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                text = "👈 اسحب النص لتحريكه على الكارت",
                color = Color(0xFFE2E2E6),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Corner Control Shortcuts
        IconButton(
            onClick = onPositionReset,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(14.dp)
                .background(Color.Black.copy(alpha = 0.7f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Filled.CenterFocusWeak,
                contentDescription = "Reset Position",
                tint = Color(0xFFbf953f)
            )
        }

        // Saving Progress Dim Overlay
        if (isSaving) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(color = Color(0xFFbf953f))
                    Text(
                        text = "جاري معالجة وتصدير الكارت الذهبي...",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun StudioControls(
    textInput: String,
    onTextChange: (String) -> Unit,
    selectedFontIndex: Int,
    onFontSelect: (Int) -> Unit,
    selectedGradientPreset: Int,
    onGradientSelect: (Int) -> Unit,
    backgroundType: Int,
    onBackgroundSelect: (Int) -> Unit,
    sizePx: Float,
    onSizeChange: (Float) -> Unit,
    depthPx: Float,
    onDepthChange: (Float) -> Unit,
    rotationDeg: Float,
    onRotationChange: (Float) -> Unit,
    glowIntensity: Float,
    onGlowIntensityChange: (Float) -> Unit,
    glowColor: Color,
    onGlowColorChange: (Color) -> Unit,
    extrusionAngle: Float,
    onExtrusionAngleChange: (Float) -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    lastSavedUri: Uri?,
    onQueueRender: () -> Unit
) {
    val fonts = listOf(
        "الرقعة الكلاسيكي",
        "القاهرة الهندسي",
        "لاليزار العريض",
        "النسخي الفاخر",
        "الكوفي المربع",
        "الكوني الحديث"
    )

    val gradients = listOf(
        "الذهب الملكي" to Color(0xFFbf953f),
        "الذهب الوردي" to Color(0xFFe78191),
        "الزمرد المشع" to Color(0xFF43C6AC),
        "البلاتين الفضي" to Color(0xFFd3d3d3)
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {

        // Controls Box 1: Text Field
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlassCard(RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "✍️ نص التهنئة (ادعم السطور المتعددة)",
                    color = Color(0xFFD0BCFF),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = textInput,
                    onValueChange = onTextChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ghaith_text_input"),
                    placeholder = {
                        Text(
                            "اكتب تهنئتك هنا...",
                            fontSize = 13.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFbf953f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                        focusedContainerColor = Color(0x16FFFFFF),
                        unfocusedContainerColor = Color(0x08FFFFFF),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        fontFamily = FontFamily.SansSerif
                    )
                )
            }
        }

        // Controls Box 2: Font Selection
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlassCard(RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "🎨 خط التصميم",
                    color = Color(0xFFD0BCFF),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
                
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(fonts.size) { index ->
                        val isSelected = selectedFontIndex == index
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) Color(0xFFbf953f).copy(alpha = 0.2f)
                                    else Color.White.copy(alpha = 0.04f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) Color(0xFFbf953f) else Color.White.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onFontSelect(index) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = fonts[index],
                                color = if (isSelected) Color(0xFFfcf6ba) else Color.LightGray,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Controls Box 3: Metallic Finish Gradients
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlassCard(RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "✨ طلاء الذهب والـ 3D",
                    color = Color(0xFFD0BCFF),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    gradients.forEachIndexed { index, pair ->
                        val isSelected = selectedGradientPreset == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) Color.White.copy(alpha = 0.08f)
                                    else Color.White.copy(alpha = 0.02f)
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) pair.second else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onGradientSelect(index) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(pair.second)
                                )
                                Text(
                                    text = pair.first,
                                    color = if (isSelected) Color.White else Color.Gray,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Controls Box 4: Background Selection
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlassCard(RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "🖼️ خلفية التصميم",
                    color = Color(0xFFD0BCFF),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Default grad
                    BackgroundOptionChip(
                        title = "تدرج افتراضي",
                        isSelected = backgroundType == 0,
                        onClick = { onBackgroundSelect(0) },
                        modifier = Modifier.weight(1f)
                    )
                    // Template 1
                    BackgroundOptionChip(
                        title = "تمبلت الزمرد",
                        isSelected = backgroundType == 1,
                        onClick = { onBackgroundSelect(1) },
                        modifier = Modifier.weight(1f)
                    )
                    // Template 2
                    BackgroundOptionChip(
                        title = "تمبلت كهرومغناطيسي",
                        isSelected = backgroundType == 2,
                        onClick = { onBackgroundSelect(2) },
                        modifier = Modifier.weight(1.2f)
                    )
                    // Gallery picked
                    BackgroundOptionChip(
                        title = "معرض الصور 📁",
                        isSelected = backgroundType == 3,
                        onClick = { onBackgroundSelect(3) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Controls Box 5: Detail Customization Sliders
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlassCard(RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Size
                SliderControlRow(
                    label = "تعديل الحجم",
                    value = sizePx,
                    valueRange = 60f..250f,
                    onValueChange = onSizeChange,
                    displayValue = "${sizePx.toInt()} px"
                )

                // Depth (3D)
                SliderControlRow(
                    label = "عمق الـ 3D للخط",
                    value = depthPx,
                    valueRange = 0f..45f,
                    onValueChange = onDepthChange,
                    displayValue = "${depthPx.toInt()} px"
                )

                // Rotation
                SliderControlRow(
                    label = "زاوية الميلان",
                    value = rotationDeg,
                    valueRange = -180f..180f,
                    onValueChange = onRotationChange,
                    displayValue = "${rotationDeg.toInt()}°"
                )

                // Glow Intensity
                SliderControlRow(
                    label = "قوة الوهج الذهبي",
                    value = glowIntensity,
                    valueRange = 0f..30f,
                    onValueChange = onGlowIntensityChange,
                    displayValue = "${glowIntensity.toInt()}"
                )

                // Extrusion Shadow Projection Angle Slider
                SliderControlRow(
                    label = "اتجاه عمق الـ 3D (الإضاءة)",
                    value = extrusionAngle,
                    valueRange = 0f..360f,
                    onValueChange = onExtrusionAngleChange,
                    displayValue = "${extrusionAngle.toInt()}°"
                )
            }
        }

        // Save & Share Buttons Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onExport,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("apply_conversion_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFbf953f),
                    contentColor = Color(0xFF0F1115)
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFfcf6ba))
            ) {
                Icon(Icons.Filled.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "💾 حفظ التصميم PNG",
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp
                )
            }

            Button(
                onClick = onShare,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0x30FFFFFF),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "💫 نشر التهنئة",
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onQueueRender,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("send_to_webhook_render_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF381E72).copy(alpha = 0.3f),
                contentColor = Color(0xFFD0BCFF)
            ),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFFD0BCFF).copy(alpha = 0.25f))
        ) {
            Icon(Icons.Filled.Sync, contentDescription = null, tint = Color(0xFFD0BCFF))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "⚡ إرسال المخطوطة الحالية إلى خادم الرندرة",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = Color(0xFFD0BCFF)
            )
        }
    }
}

@Composable
fun BackgroundOptionChip(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isSelected) Color(0xFFbf953f).copy(alpha = 0.15f)
                else Color.White.copy(alpha = 0.03f)
            )
            .border(
                width = 1.dp,
                color = if (isSelected) Color(0xFFbf953f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) Color(0xFFfcf6ba) else Color.Gray,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SliderControlRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    displayValue: String
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = displayValue,
                color = Color(0xFFbf953f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFFbf953f),
                activeTrackColor = Color(0xFFbf953f),
                inactiveTrackColor = Color.White.copy(alpha = 0.08f)
            )
        )
    }
}


// UNIFIED DRAWING CORE FOR 3D GOLD ARABIC CALLIGRAPHY
fun draw3DCalligraphy(
    canvas: android.graphics.Canvas,
    width: Int,
    height: Int,
    text: String,
    fontIndex: Int,
    fontSize: Float,
    textX: Float,
    textY: Float,
    depth: Float,
    rotation: Float,
    extrusionAngle: Float,
    gradientPreset: Int,
    glowIntensityId: Float,
    glowColor: Color,
    backgroundImage: Bitmap?,
    context: Context
) {
    // 1. Draw Background (Cover Aspect ratio cropping)
    if (backgroundImage != null) {
        val src = Rect(0, 0, backgroundImage.width, backgroundImage.height)
        val canvasAspect = width.toFloat() / height
        val bgAspect = backgroundImage.width.toFloat() / backgroundImage.height
        if (bgAspect > canvasAspect) {
            val targetWidth = (height * bgAspect).toInt()
            val left = - (targetWidth - width) / 2
            val dstRect = Rect(left, 0, left + targetWidth, height)
            canvas.drawBitmap(backgroundImage, src, dstRect, null)
        } else {
            val targetHeight = (width / bgAspect).toInt()
            val top = - (targetHeight - height) / 2
            val dstRect = Rect(0, top, width, top + targetHeight)
            canvas.drawBitmap(backgroundImage, src, dstRect, null)
        }
    } else {
        // Linear Gradient Background matching VOID layout
        val gradPaint = Paint().apply {
            isAntiAlias = true
            isFilterBitmap = true
            val shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                android.graphics.Color.parseColor("#0f2027"),
                android.graphics.Color.parseColor("#2c5364"),
                Shader.TileMode.CLAMP
            )
            this.shader = shader
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), gradPaint)
    }

    // 2. Decorative Golden Grid/Border Accent
    val borderPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeWidth = 6f
        val goldShader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(
                android.graphics.Color.parseColor("#bf953f"),
                android.graphics.Color.parseColor("#fcf6ba"),
                android.graphics.Color.parseColor("#b38728"),
                android.graphics.Color.parseColor("#fcf6ba"),
                android.graphics.Color.parseColor("#aa771c")
            ),
            null,
            Shader.TileMode.CLAMP
        )
        shader = goldShader
    }
    val paddingOffset = 26f
    canvas.drawRoundRect(paddingOffset, paddingOffset, width - paddingOffset, height - paddingOffset, 36f, 36f, borderPaint)

    // Inner subtle thin gold border
    val borderInnerPaint = Paint(borderPaint).apply {
        strokeWidth = 1.5f
    }
    val innerPaddingOffset = 38f
    canvas.drawRoundRect(innerPaddingOffset, innerPaddingOffset, width - innerPaddingOffset, height - innerPaddingOffset, 28f, 28f, borderInnerPaint)

    // 3. Prepare Base Calligraphy Text Configuration
    val textPaint = Paint().apply {
        isAntiAlias = true
        isSubpixelText = true
        textAlign = Paint.Align.CENTER
        textSize = fontSize
        color = android.graphics.Color.parseColor("#fcf6ba")
        
        // Custom system fonts mapped offline for absolute compile reliability
        typeface = when (fontIndex) {
            0 -> Typeface.create("serif", Typeface.BOLD_ITALIC) // Riq'ah Calligraphy
            1 -> Typeface.create("sans-serif-condensed", Typeface.BOLD) // Cairo
            2 -> Typeface.create("sans-serif-black", Typeface.BOLD) // Lalezar heavy
            3 -> Typeface.create("serif", Typeface.NORMAL) // Amiri Traditional
            4 -> Typeface.create("monospace", Typeface.BOLD) // Kufi structured
            5 -> Typeface.create("sans-serif-thin", Typeface.BOLD_ITALIC) // Futuristic Technolog
            else -> Typeface.DEFAULT_BOLD
        }
    }

    // Save state for localized 2D transformation matrix
    canvas.save()
    val finalX = width / 2f + textX
    val finalY = height / 2.1f + textY
    canvas.translate(finalX, finalY)
    canvas.rotate(rotation)

    val lines = text.split("\n")
    val leading = fontSize * 1.35f
    val fullStackHeight = (lines.size - 1) * leading
    val startY = -fullStackHeight / 2f

    // 4. DRAW DISTANT REALISTIC CAST DROP SHADOW
    if (depth > 0f) {
        val angleRadShadow = Math.toRadians(extrusionAngle.toDouble())
        val shadowDistance = depth * 1.4f + 10f
        val shX = (shadowDistance * Math.cos(angleRadShadow)).toFloat()
        val shY = (shadowDistance * Math.sin(angleRadShadow)).toFloat()
        
        val shadowPaint = Paint(textPaint).apply {
            color = android.graphics.Color.parseColor("#B0000000") // Rich translucent shadow
            shader = null
            style = Paint.Style.FILL
            setShadowLayer(14f + depth * 0.4f, 0f, 0f, android.graphics.Color.BLACK)
        }
        lines.forEachIndexed { idx, line ->
            val computedY = startY + (idx * leading) + shY
            canvas.drawText(line, shX, computedY, shadowPaint)
        }
    }

    // 5. DRAW EXTRUDED 3D DEPTH SHADOW IN PROGRESSIVE LIGHTING LAYERS
    if (depth > 0f) {
        val colorStart = when (gradientPreset) {
            1 -> android.graphics.Color.parseColor("#3a0f14") // Deep Rose Gold deep shadow
            2 -> android.graphics.Color.parseColor("#051c0d") // Deep Emerald deep shadow
            3 -> android.graphics.Color.parseColor("#151515") // Deep Platinum deep shadow
            else -> android.graphics.Color.parseColor("#3d2105") // Deep Gold deep shadow
        }
        val colorEnd = when (gradientPreset) {
            1 -> android.graphics.Color.parseColor("#c15b6d") // Radiating Rose Gold side
            2 -> android.graphics.Color.parseColor("#387f52") // Radiating Emerald side
            3 -> android.graphics.Color.parseColor("#a5a5a5") // Radiating Platinum side
            else -> android.graphics.Color.parseColor("#a3792c") // Radiating Gold side
        }

        val extrudePaint = Paint(textPaint).apply {
            shader = null
            style = Paint.Style.FILL_AND_STROKE
            strokeJoin = Paint.Join.ROUND
            strokeWidth = fontSize * 0.015f + 2f // Thick stroke to fill sub-pixel gaps beautifully
        }

        // Draw multiple step layers to create a solid progressive gradient extrude
        val layerStep = 0.5f
        var currentD = layerStep
        val angleRad = Math.toRadians(extrusionAngle.toDouble())
        
        while (currentD <= depth) {
            val dX = (currentD * Math.cos(angleRad)).toFloat()
            val dY = (currentD * Math.sin(angleRad)).toFloat()
            
            val fraction = currentD / depth
            extrudePaint.color = interpolateColor(colorStart, colorEnd, fraction)
            
            lines.forEachIndexed { idx, line ->
                val computedY = startY + (idx * leading) + dY
                canvas.drawText(line, dX, computedY, extrudePaint)
            }
            currentD += layerStep
        }
    }

    // 6. DRAW AMBIENT RADIATING BASE GLOW LAYER
    if (glowIntensityId > 0f) {
        val ambientColor = when (gradientPreset) {
            1 -> android.graphics.Color.parseColor("#50e78191")
            2 -> android.graphics.Color.parseColor("#5043C6AC")
            3 -> android.graphics.Color.parseColor("#50d3d3d3")
            else -> android.graphics.Color.parseColor("#50ffd700")
        }
        val glowPaint = Paint(textPaint).apply {
            color = ambientColor
            shader = null
            style = Paint.Style.FILL
            setShadowLayer(glowIntensityId, 0f, 0f, ambientColor)
        }
        lines.forEachIndexed { idx, line ->
            val computedY = startY + (idx * leading)
            canvas.drawText(line, 0f, computedY, glowPaint)
        }
    }

    // 7. DRAW TOP METALLIC GRADIENT LAYER
    val topPaint = Paint(textPaint).apply {
        val metallicShader = when (gradientPreset) {
            1 -> { // Rose Gold Preset
                LinearGradient(
                    -fontSize * 2f, -fontSize, fontSize * 2f, fontSize,
                    intArrayOf(
                        android.graphics.Color.parseColor("#fcf1f2"),
                        android.graphics.Color.parseColor("#f3a1ac"),
                        android.graphics.Color.parseColor("#ffdcdb"),
                        android.graphics.Color.parseColor("#e78191"),
                        android.graphics.Color.parseColor("#ffdcdb"),
                        android.graphics.Color.parseColor("#b85465")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            2 -> { // Emerald Forest Accent
                LinearGradient(
                    -fontSize * 2f, -fontSize, fontSize * 2f, fontSize,
                    intArrayOf(
                        android.graphics.Color.parseColor("#e0fbeb"),
                        android.graphics.Color.parseColor("#56ab2f"),
                        android.graphics.Color.parseColor("#a8ff78"),
                        android.graphics.Color.parseColor("#43C6AC"),
                        android.graphics.Color.parseColor("#12c2e9")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            3 -> { // Platinum Silver
                LinearGradient(
                    -fontSize * 2f, -fontSize, fontSize * 2f, fontSize,
                    intArrayOf(
                        android.graphics.Color.parseColor("#f8f9fa"),
                        android.graphics.Color.parseColor("#d3d3d3"),
                        android.graphics.Color.parseColor("#ffffff"),
                        android.graphics.Color.parseColor("#aeaeae"),
                        android.graphics.Color.parseColor("#5c5c5c")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            else -> { // Classic Royal Gold
                LinearGradient(
                    -fontSize * 2f, -fontSize, fontSize * 2f, fontSize,
                    intArrayOf(
                        android.graphics.Color.parseColor("#fffdf5"),
                        android.graphics.Color.parseColor("#bf953f"),
                        android.graphics.Color.parseColor("#fcf6ba"),
                        android.graphics.Color.parseColor("#b38728"),
                        android.graphics.Color.parseColor("#fcf6ba"),
                        android.graphics.Color.parseColor("#aa771c")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        }
        shader = metallicShader
    }

    lines.forEachIndexed { idx, line ->
        val computedY = startY + (idx * leading)
        canvas.drawText(line, 0f, computedY, topPaint)
    }

    // 8. DRAW FRONT SURFACE CONTURAL HIGHLIGHTS (BEVEL SOLID BORDER)
    val outlinePaint = Paint(textPaint).apply {
        color = when (gradientPreset) {
            1 -> android.graphics.Color.parseColor("#fff5f6") // Shining rose border
            2 -> android.graphics.Color.parseColor("#eafdff") // Shining green-emerald border
            3 -> android.graphics.Color.parseColor("#ffffff") // Shining platinum border
            else -> android.graphics.Color.parseColor("#fffae8") // Shining gold border
        }
        shader = null
        style = Paint.Style.STROKE
        strokeWidth = fontSize * 0.015f + 1f // Precise stroke surrounding letter contours
        strokeJoin = Paint.Join.ROUND
    }
    lines.forEachIndexed { idx, line ->
        val computedY = startY + (idx * leading)
        canvas.drawText(line, 0f, computedY, outlinePaint)
    }

    // Restore matrix adjustments
    canvas.restore()
}


// EXPORT CANVAS TO DEVICE STORAGE AS HIGH QUALITY PNG
suspend fun exportCanvasToPNG(
    context: Context,
    text: String,
    fontIndex: Int,
    fontSize: Float,
    textX: Float,
    textY: Float,
    depth: Float,
    rotation: Float,
    extrusionAngle: Float,
    gradientPreset: Int,
    glowIntensity: Float,
    glowColor: Color,
    backgroundImage: Bitmap?,
    setSaving: (Boolean) -> Unit
): Uri? {
    setSaving(true)
    return withContext(Dispatchers.IO) {
        val width = 1200
        val height = 950
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvasObj = android.graphics.Canvas(bitmap)

        draw3DCalligraphy(
            canvas = canvasObj,
            width = width,
            height = height,
            text = text,
            fontIndex = fontIndex,
            fontSize = fontSize,
            textX = textX,
            textY = textY,
            depth = depth,
            rotation = rotation,
            extrusionAngle = extrusionAngle,
            gradientPreset = gradientPreset,
            glowIntensityId = glowIntensity,
            glowColor = glowColor,
            backgroundImage = backgroundImage,
            context = context
        )

        val fileName = "GLYPH_GOLD_${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/GlyphGoldDesigns")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        var savedUri: Uri? = null
        try {
            val imgUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (imgUri != null) {
                resolver.openOutputStream(imgUri).use { os ->
                    if (os != null) {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, os)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(imgUri, contentValues, null, null)
                }
                savedUri = imgUri
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            bitmap.recycle()
            withContext(Dispatchers.Main) {
                setSaving(false)
            }
        }
        savedUri
    }
}

suspend fun exportCanvasToPNGAndAlert(
    context: Context,
    text: String,
    fontIndex: Int,
    fontSize: Float,
    textX: Float,
    textY: Float,
    depth: Float,
    rotation: Float,
    extrusionAngle: Float,
    gradientPreset: Int,
    glowIntensity: Float,
    glowColor: Color,
    backgroundImage: Bitmap?,
    setSaving: (Boolean) -> Unit,
    setSavedUri: (Uri) -> Unit
) {
    val resultUri = exportCanvasToPNG(
        context = context,
        text = text,
        fontIndex = fontIndex,
        fontSize = fontSize,
        textX = textX,
        textY = textY,
        depth = depth,
        rotation = rotation,
        extrusionAngle = extrusionAngle,
        gradientPreset = gradientPreset,
        glowIntensity = glowIntensity,
        glowColor = glowColor,
        backgroundImage = backgroundImage,
        setSaving = setSaving
    )

    withContext(Dispatchers.Main) {
        if (resultUri != null) {
            setSavedUri(resultUri)
            Toast.makeText(context, "تم حفظ الكارت الذهبي بنجاح في المعرض! 💾🤩", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(context, "فشل حفظ الملف. يرجى التحقق من الصلاحيات.", Toast.LENGTH_LONG).show()
        }
    }
}

// Helper to smoothly blend extrusion depth colors
private fun interpolateColor(colorStart: Int, colorEnd: Int, fraction: Float): Int {
    val aStart = (colorStart shr 24) and 0xFF
    val rStart = (colorStart shr 16) and 0xFF
    val gStart = (colorStart shr 8) and 0xFF
    val bStart = colorStart and 0xFF

    val aEnd = (colorEnd shr 24) and 0xFF
    val rEnd = (colorEnd shr 16) and 0xFF
    val gEnd = (colorEnd shr 8) and 0xFF
    val bEnd = colorEnd and 0xFF

    val a = (aStart + (aEnd - aStart) * fraction).toInt()
    val r = (rStart + (rEnd - rStart) * fraction).toInt()
    val g = (gStart + (gEnd - gStart) * fraction).toInt()
    val b = (bStart + (bEnd - bStart) * fraction).toInt()

    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

fun shareDesign(context: Context, uri: Uri) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "صممت هذا الكارت الذهبي الفاخر باستخدام تطبيق Glyph Gold! ✨✍️")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "نشر تصميمك الفاخر"))
    } catch (e: Exception) {
        Toast.makeText(context, "عذراً، فشل بدء النشر", Toast.LENGTH_SHORT).show()
    }
}




fun Modifier.glassmorphicBackground(): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height
    // Gradient bubble 1 (Top Left Deep Purple/Indigo)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF6750A4).copy(alpha = 0.25f), Color.Transparent),
            center = androidx.compose.ui.geometry.Offset(-w * 0.15f, -h * 0.15f),
            radius = w * 0.95f
        ),
        radius = w * 0.95f,
        center = androidx.compose.ui.geometry.Offset(-w * 0.15f, -h * 0.15f)
    )
    // Gradient bubble 2 (Right Top/Center Purple Violet)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF381E72).copy(alpha = 0.35f), Color.Transparent),
            center = androidx.compose.ui.geometry.Offset(w * 1.15f, h * 0.22f),
            radius = w * 0.85f
        ),
        radius = w * 0.85f,
        center = androidx.compose.ui.geometry.Offset(w * 1.15f, h * 0.22f)
    )
    // Gradient bubble 3 (Bottom Left Glow)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF4F378B).copy(alpha = 0.20f), Color.Transparent),
            center = androidx.compose.ui.geometry.Offset(w * 0.25f, h * 1.15f),
            radius = w * 1.05f
        ),
        radius = w * 1.05f,
        center = androidx.compose.ui.geometry.Offset(w * 0.25f, h * 1.15f)
    )
}

fun Modifier.frostedGlassCard(
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(24.dp)
): Modifier = this
    .clip(shape)
    .background(Color.White.copy(alpha = 0.04f))
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.02f)
            )
        ),
        shape = shape
    )

@Composable
fun GhaithBottomNav(currentTab: String, onTabSelected: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        NavigationBar(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(32.dp))
                .testTag("ghaith_bottom_nav"),
            containerColor = Color(0xE01C1B1F),
            tonalElevation = 4.dp,
            windowInsets = WindowInsets(0.dp)
        ) {
            NavigationBarItem(
                selected = currentTab == "home",
                onClick = { onTabSelected("home") },
                label = { Text("الاستوديو", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFFD0BCFF)) },
                icon = { Icon(Icons.Filled.ColorLens, contentDescription = "Studio Tab", tint = Color(0xFFD0BCFF)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFF381E72),
                    selectedTextColor = Color(0xFFD0BCFF),
                    indicatorColor = Color(0xFFbf953f),
                    unselectedIconColor = Color(0xFFCAC4D0),
                    unselectedTextColor = Color(0xFFCAC4D0)
                ),
                modifier = Modifier.testTag("nav_btn_home")
            )

            NavigationBarItem(
                selected = currentTab == "jobs",
                onClick = { onTabSelected("jobs") },
                label = { Text("سجل الرندرة", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFFD0BCFF)) },
                icon = { Icon(Icons.Filled.List, contentDescription = "Jobs Tab", tint = Color(0xFFD0BCFF)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFF381E72),
                    selectedTextColor = Color(0xFFD0BCFF),
                    indicatorColor = Color(0xFFbf953f),
                    unselectedIconColor = Color(0xFFCAC4D0),
                    unselectedTextColor = Color(0xFFCAC4D0)
                ),
                modifier = Modifier.testTag("nav_btn_jobs")
            )
        }
    }
}

@Composable
fun JobsDashboardScreen(
    viewModel: GhaithViewModel,
    modifier: Modifier = Modifier,
    initialTitle: String = ""
) {
    val jobs by viewModel.allJobs.collectAsState()
    
    // Inputs state
    var titleInput by remember { mutableStateOf(initialTitle) }
    var selectedStyle by remember { mutableStateOf("الذهب الملكي") }
    var selectedResolution by remember { mutableStateOf("1080p Full HD") }
    var webhookUrlInput by remember { mutableStateOf("") }
    var apiTokenInput by remember { mutableStateOf("") }
    
    LaunchedEffect(initialTitle) {
        if (titleInput.isBlank() && initialTitle.isNotBlank()) {
            titleInput = initialTitle
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section titles & header
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd
        ) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "سجل معالجة الويب هوك & الرندرة ⚡",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Right
                )
                Text(
                    text = "قم بجدولة وتشغيل مهام معالجة الفيديوهات والرندرة ثلاثية الأبعاد عبر الويب هوك.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    textAlign = TextAlign.Right
                )
            }
        }

        // Form to Queue new Job
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlassCard(RoundedCornerShape(24.dp))
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "✨ إضافة مهمة رندرة جديدة للطابور",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color(0xFFbf953f),
                    modifier = Modifier.align(Alignment.End)
                )

                // Title Input
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("مضمون المخطوطة / عنوان المهمة", textAlign = TextAlign.Right) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFbf953f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.12f)
                    ),
                    singleLine = true
                )

                // Selection of style & resolution in Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Resolution Column
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الدقة المستهدفة (Resolution)",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            modifier = Modifier.align(Alignment.End).padding(bottom = 4.dp)
                        )
                        var resExpanded by remember { mutableStateOf(false) }
                        Box {
                            Button(
                                onClick = { resExpanded = true },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.05f)),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(selectedResolution, color = Color.White, fontSize = 12.sp)
                            }
                            DropdownMenu(
                                expanded = resExpanded,
                                onDismissRequest = { resExpanded = false }
                            ) {
                                listOf("1080p Full HD", "4K Ultra HD", "8K Extreme", "720p Mobile").forEach { res ->
                                    DropdownMenuItem(
                                        text = { Text(res) },
                                        onClick = {
                                            selectedResolution = res
                                            resExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Style Column
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "نمط المخطوطة الفنية",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            modifier = Modifier.align(Alignment.End).padding(bottom = 4.dp)
                        )
                        var styleExpanded by remember { mutableStateOf(false) }
                        Box {
                            Button(
                                onClick = { styleExpanded = true },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.05f)),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(selectedStyle, color = Color.White, fontSize = 12.sp)
                            }
                            DropdownMenu(
                                expanded = styleExpanded,
                                onDismissRequest = { styleExpanded = false }
                            ) {
                                listOf("الذهب الملكي", "الذهب الوردي", "الزمرد المشع", "البلاتين الفضي").forEach { style ->
                                    DropdownMenuItem(
                                        text = { Text(style) },
                                        onClick = {
                                            selectedStyle = style
                                            styleExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Webhook URL
                OutlinedTextField(
                    value = webhookUrlInput,
                    onValueChange = { webhookUrlInput = it },
                    label = { Text("رابط الويب هوك الخاص بك (اختياري / للمحاكاة)", textAlign = TextAlign.Right) },
                    placeholder = { Text("https://your-server.com/api/render", color = Color.DarkGray) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFbf953f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.12f)
                    ),
                    singleLine = true
                )

                // API Bearer Token
                OutlinedTextField(
                    value = apiTokenInput,
                    onValueChange = { apiTokenInput = it },
                    label = { Text("رمز المصادقة الآمن API Token", textAlign = TextAlign.Right) },
                    placeholder = { Text("Bearer sk_live_...", color = Color.DarkGray) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFbf953f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.12f)
                    ),
                    singleLine = true
                )

                // Queue Button
                Button(
                    onClick = {
                        if (titleInput.isNotBlank()) {
                            viewModel.insertJob(
                                title = titleInput,
                                style = selectedStyle,
                                resolution = selectedResolution,
                                webhookUrl = webhookUrlInput,
                                apiToken = apiTokenInput
                            )
                            titleInput = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFbf953f),
                        contentColor = Color(0xFF0F1115)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    enabled = titleInput.isNotBlank()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("إضافة المهمة إلى قائمة الانتظار", fontWeight = FontWeight.Black)
                }
            }
        }

        // Horizontal Line divider & Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (jobs.isNotEmpty()) {
                TextButton(
                    onClick = { viewModel.clearAllJobs() },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Red.copy(alpha = 0.8f))
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("حذف وتصفير")
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            Text(
                text = "الطلبات الحالية والمنفذة (${jobs.size})",
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontSize = 14.sp
            )
        }

        // Jobs Scrollable List
        if (jobs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .frostedGlassCard(RoundedCornerShape(20.dp))
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(42.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "لا توجد مهام رندرة مضافة حالياً",
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "قم بجدولة رندرة عبر النموذج بالأعلى أو بالنقر على إرسال الويب هوك من الاستوديو.",
                        color = Color.DarkGray,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(jobs) { job ->
                    JobListItemCard(
                        job = job,
                        onTrigger = { viewModel.triggerJobWebhook(job) },
                        onDelete = { viewModel.deleteJob(job.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun JobListItemCard(
    job: com.example.data.GhaithJob,
    onTrigger: () -> Unit,
    onDelete: () -> Unit
) {
    var logsExpanded by remember { mutableStateOf(false) }
    
    val badgeColor = when (job.status) {
        "Queued" -> Color(0xFFE2B93B)
        "Processing" -> Color(0xFF3B9DE2)
        "Completed" -> Color(0xFF2ECC71)
        "Failed" -> Color(0xFFE74C3C)
        else -> Color.Gray
    }
    
    val badgeText = when (job.status) {
        "Queued" -> "في الانتظار"
        "Processing" -> "جاري الرندرة..."
        "Completed" -> "اكتمل بنجاح"
        "Failed" -> "فشل الاتصال"
        else -> job.status
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlassCard(RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Actions
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f))
                    }
                    if (job.status == "Queued" || job.status == "Failed") {
                        IconButton(onClick = onTrigger) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = Color(0xFF2ECC71))
                        }
                    } else if (job.status == "Processing") {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF3B9DE2)
                        )
                    }
                }

                // Info block
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = job.videoTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Right
                    )
                    Row(
                        modifier = Modifier.padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${job.style} • ${job.resolution}",
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(badgeColor.copy(alpha = 0.15f))
                                .border(1.dp, badgeColor, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeText,
                                color = badgeColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Webhook destination indicator
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable { logsExpanded = !logsExpanded }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (logsExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color.Gray
                )
                
                Text(
                    text = if (job.webhookUrl.isBlank()) "محاكاة خادم محلي (بيئة تجريبية معزولة)" 
                           else job.webhookUrl,
                    color = if (job.webhookUrl.isBlank()) Color.LightGray else Color(0xFF3B9DE2),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.weight(1f)
                )
                
                Icon(
                    Icons.Filled.Link,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.padding(start = 4.dp).size(14.dp)
                )
            }

            // Response trace
            if (logsExpanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF050709))
                        .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "تفاصيل العملية وتقرير الاتفاقية (Service Trace Logs):",
                        fontSize = 10.sp,
                        color = Color(0xFFbf953f),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.End)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = job.responseLog,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF2ECC71).copy(alpha = 0.85f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Left,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
