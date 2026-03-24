package com.example.mobilepazzle

import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ImagePuzzleGame(
    onGameComplete: () -> Unit = {},
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val gridSize = 3 // 3x3 grid

    val tileSize = screenWidth / gridSize

    var tiles by remember { mutableStateOf<List<Tile>>(emptyList()) }
    var isGameCompleted by remember { mutableStateOf(false) }
    var showWinDialog by remember { mutableStateOf(false) }
    var selectedTileIndex by remember { mutableStateOf<Int?>(null) }
    var isShuffling by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }

    val scope = rememberCoroutineScope()

    fun createPlaceholderBitmap(): ImageBitmap {
        return ImageBitmap(100, 100)
    }

    fun initializeGame(pieces: List<ImageBitmap>) {
        val initialTiles = mutableListOf<Tile>()
        for (i in 0 until gridSize * gridSize) {
            initialTiles.add(
                Tile(
                    id = i,
                    imageBitmap = pieces.getOrNull(i) ?: createPlaceholderBitmap(),
                    correctPosition = i
                )
            )
        }
        tiles = initialTiles
        isGameCompleted = false
        selectedTileIndex = null
    }

    fun shuffleTiles() {
        scope.launch {
            isShuffling = true
            val shuffledList = tiles.toMutableList()

            repeat(50) {
                val index1 = (0 until shuffledList.size).random()
                val index2 = (0 until shuffledList.size).random()
                if (index1 != index2) {
                    val temp = shuffledList[index1]
                    shuffledList[index1] = shuffledList[index2]
                    shuffledList[index2] = temp
                }
                tiles = shuffledList.toList()
                delay(5)
            }
            isShuffling = false
            isGameCompleted = false
            selectedTileIndex = null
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

    LaunchedEffect(Unit) {
        loadAndSplitImage(context)
    }

    fun checkWinCondition() {
        val isWin = tiles.withIndex().all { (index, tile) ->
            tile.correctPosition == index
        }

        if (isWin && !isGameCompleted) {
            isGameCompleted = true
            showWinDialog = true
            onGameComplete()
        }
    }

    fun moveTile(tileIndex: Int) {
        if (isGameCompleted || isShuffling || isLoading) return

        if (selectedTileIndex == null) {
            selectedTileIndex = tileIndex
        } else {
            val newTiles = tiles.toMutableList()
            val selectedIndex = selectedTileIndex!!

            val temp = newTiles[selectedIndex]
            newTiles[selectedIndex] = newTiles[tileIndex]
            newTiles[tileIndex] = temp

            tiles = newTiles
            selectedTileIndex = null

            checkWinCondition()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF667eea),
                        Color(0xFF764ba2)
                    )
                )
            )
    ) {
        if (isLoading) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Loading puzzle...",
                    color = Color.White,
                    fontSize = 16.sp
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .padding(top = 50.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Image Puzzle",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                if (!isGameCompleted && !isShuffling) {
                    Button(
                        onClick = { shuffleTiles() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF8F0716)
                        ),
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

                            PuzzleTile(
                                tile = tile,
                                tileSize = tileSize,
                                isSelected = selectedTileIndex == index,
                                isAnimating = isShuffling,
                                onClick = { moveTile(index) }
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun PuzzleTile(
    tile: Tile,
    tileSize: Dp,
    isSelected: Boolean,
    isAnimating: Boolean,
    onClick: () -> Unit,
) {
    val transition = updateTransition(
        targetState = isSelected,
        label = "selection"
    )

    val scale by transition.animateFloat(
        transitionSpec = { spring(stiffness = Spring.StiffnessMediumLow) },
        label = "scale"
    ) { selected ->
        if (selected) 0.95f else 1f
    }

    Box(
        modifier = Modifier
            .size(tileSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                enabled = !isAnimating,
                onClick = onClick
            )
    ) {
       Image(
            bitmap = tile.imageBitmap,
            contentDescription = "Puzzle piece ${tile.id}",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF667eea).copy(alpha = 0.3f))
            )
        }
    }
}

data class Tile(
    val id: Int,
    val imageBitmap: ImageBitmap,
    val correctPosition: Int,
)