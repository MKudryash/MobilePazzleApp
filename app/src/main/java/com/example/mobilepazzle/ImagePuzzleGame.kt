package com.example.mobilepazzle

import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ImagePuzzleGame(
    onGameComplete: () -> Unit = {}
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val gridSize = 3

    val tileSize = screenWidth / gridSize

    var tiles by remember { mutableStateOf<List<Tile>>(emptyList()) }
    var isGameCompleted by remember { mutableStateOf(false) }
    var showWinDialog by remember { mutableStateOf(false) }
    var isShuffling by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }

    var draggedTileIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var dragStartPosition by remember { mutableStateOf(Offset.Zero) }

    val tilePositions = remember { mutableStateMapOf<Int, Offset>() }

    val scope = rememberCoroutineScope()

    fun createPlaceholderBitmap(): ImageBitmap = ImageBitmap(100, 100)

    fun initializeGame(pieces: List<ImageBitmap>) {
        tiles = List(gridSize * gridSize) { i ->
            Tile(
                id = i,
                imageBitmap = pieces.getOrNull(i) ?: createPlaceholderBitmap(),
                correctPosition = i
            )
        }
        isGameCompleted = false
        draggedTileIndex = null
    }

    fun checkWinCondition(currentTiles: List<Tile>) {
        val isWin = currentTiles.withIndex().all { (index, tile) -> tile.correctPosition == index }
        if (isWin && !isGameCompleted) {
            isGameCompleted = true
            showWinDialog = true
            onGameComplete()
        }
    }

    fun swapTiles(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        val newTiles = tiles.toMutableList()
        val temp = newTiles[fromIndex]
        newTiles[fromIndex] = newTiles[toIndex]
        newTiles[toIndex] = temp
        tiles = newTiles
        checkWinCondition(newTiles)
    }

    fun shuffleTiles() {
        scope.launch {
            isShuffling = true
            val shuffledList = tiles.toMutableList()
            repeat(50) {
                val i1 = (0 until shuffledList.size).random()
                val i2 = (0 until shuffledList.size).random()
                if (i1 != i2) {
                    val temp = shuffledList[i1]
                    shuffledList[i1] = shuffledList[i2]
                    shuffledList[i2] = temp
                }
                tiles = shuffledList.toList()
                delay(5)
            }
            isShuffling = false
            isGameCompleted = false
            draggedTileIndex = null
        }
    }

    fun loadAndSplitImage(context: Context) {
        try {
            val splitter = ImageSplitter()
            val pieces = splitter.splitImageIntoPieces(
                resourceId = R.drawable.dragon,
                context = context,
                rows = gridSize,
                cols = gridSize
            )
            initializeGame(pieces)
            isLoading = false
            scope.launch {
                delay(500)
                shuffleTiles()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { loadAndSplitImage(context) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF667eea), Color(0xFF764ba2))
                )
            )
    ) {
        if (isLoading) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Loading puzzle...", color = Color.White, fontSize = 16.sp)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .padding(top = 50.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!isGameCompleted && !isShuffling) {
                    Button(
                        onClick = { shuffleTiles() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9D1038))
                    ) {
                        Text("Shuffle", color = Color.White)
                    }
                }
                if (showWinDialog) {
                    Text("Congratulations! 🎉")
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .shadow(8.dp)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridSize),
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        userScrollEnabled = false
                    ) {
                        items(tiles.size) { index ->
                            val tile = tiles[index]
                            val isDragged = draggedTileIndex == index

                            DraggablePuzzleTile(
                                tile = tile,
                                tileSize = tileSize,
                                isDragged = isDragged,
                                dragOffset = if (isDragged) dragOffset else Offset.Zero,
                                isAnimating = isShuffling,
                                onPositionChanged = { pos -> tilePositions[index] = pos },
                                onDragStart = { localOffset ->
                                    if (!isGameCompleted && !isShuffling) {
                                        draggedTileIndex = index
                                        dragOffset = Offset.Zero
                                        dragStartPosition = localOffset
                                    }
                                },
                                onDrag = { delta ->
                                    dragOffset += delta
                                },
                                onDragEnd = {
                                    val dragged = draggedTileIndex
                                    if (dragged != null) {
                                        val startPos = tilePositions[dragged] ?: Offset.Zero
                                        val pointerAbsolute = Offset(
                                            startPos.x + dragStartPosition.x + dragOffset.x,
                                            startPos.y + dragStartPosition.y + dragOffset.y
                                        )
                                        val target = tilePositions.entries
                                            .filter { (k, _) -> k != dragged }
                                            .minByOrNull { (_, pos) ->
                                                val tileSizePx = tilePositions.values
                                                    .zipWithNext { a, b -> kotlin.math.abs(b.x - a.x) }
                                                    .firstOrNull { it > 10 } ?: 300f
                                                val centerX = pos.x + tileSizePx / 2
                                                val centerY = pos.y + tileSizePx / 2
                                                val dx = pointerAbsolute.x - centerX
                                                val dy = pointerAbsolute.y - centerY
                                                dx * dx + dy * dy
                                            }?.key

                                        if (target != null) {
                                            swapTiles(dragged, target)
                                        }
                                        draggedTileIndex = null
                                        dragOffset = Offset.Zero
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }


    }
}

@Composable
fun DraggablePuzzleTile(
    tile: Tile,
    tileSize: Dp,
    isDragged: Boolean,
    dragOffset: Offset,
    isAnimating: Boolean,
    onPositionChanged: (Offset) -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val elevation by animateFloatAsState(
        targetValue = if (isDragged) 16f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "elevation"
    )
    val scale by animateFloatAsState(
        targetValue = if (isDragged) 1.08f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .size(tileSize)
            .onGloballyPositioned { coords ->
                onPositionChanged(coords.positionInRoot())
            }
            .zIndex(if (isDragged) 10f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = dragOffset.x
                translationY = dragOffset.y
                shadowElevation = elevation
            }
            .pointerInput(isAnimating) {
                if (!isAnimating) {
                    detectDragGestures(
                        onDragStart = { offset -> onDragStart(offset) },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount)
                        },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() }
                    )
                }
            }
    ) {
        Image(
            bitmap = tile.imageBitmap,
            contentDescription = "Puzzle piece ${tile.id}",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )

        if (isDragged) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.25f))
                    .border(2.dp, Color.White.copy(alpha = 0.8f))
            )
        }
    }
}

data class Tile(
    val id: Int,
    val imageBitmap: ImageBitmap,
    val correctPosition: Int
)