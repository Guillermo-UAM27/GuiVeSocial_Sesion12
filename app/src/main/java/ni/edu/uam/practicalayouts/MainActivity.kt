package ni.edu.uam.practicalayouts

import android.graphics.ImageDecoder
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ni.edu.uam.practicalayouts.ui.theme.PracticaLayoutsTheme

data class SocialPost(
    val id: Int,
    val author: String,
    val description: String,
    val imageUri: String?,
    val likes: Int,
    val isLiked: Boolean,
    val comments: List<String>
)

data class ChatMessage(
    val id: Int,
    val text: String,
    val fromMe: Boolean
)

data class SocialPerson(
    val id: Int,
    val name: String,
    val isFollowing: Boolean
)

enum class AppSection {
    PROFILE,
    PEOPLE
}

enum class PhotoTarget {
    PROFILE,
    POST
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var darkModeEnabled by rememberSaveable { mutableStateOf(false) }

            PracticaLayoutsTheme(darkTheme = darkModeEnabled, dynamicColor = false) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppEntryPoint(
                        modifier = Modifier.padding(innerPadding),
                        isDarkModeEnabled = darkModeEnabled,
                        onToggleDarkMode = { darkModeEnabled = !darkModeEnabled }
                    )
                }
            }
        }
    }
}

@Composable
fun AppEntryPoint(
    modifier: Modifier = Modifier,
    isDarkModeEnabled: Boolean,
    onToggleDarkMode: () -> Unit
) {
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(3_000)
        showSplash = false
    }

    if (showSplash) {
        SplashScreen(modifier = modifier)
    } else {
        RealSocialApp(
            modifier = modifier,
            isDarkModeEnabled = isDarkModeEnabled,
            onToggleDarkMode = onToggleDarkMode
        )
    }
}

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val splashColors = listOf(scheme.primary, scheme.secondary, scheme.tertiary)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(colors = splashColors)
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = scheme.surface.copy(alpha = 0.24f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "Logo de mi app",
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                )
                Text(
                    text = "Bienvenido",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Text(
                    text = "Cargando modo social...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun RealSocialApp(
    modifier: Modifier = Modifier,
    isDarkModeEnabled: Boolean,
    onToggleDarkMode: () -> Unit
) {
    val profileName = "Usuario UAM"
    var section by rememberSaveable { mutableStateOf(AppSection.PROFILE) }
    var profilePhotoUri by rememberSaveable { mutableStateOf<String?>(null) }
    var nextPostId by rememberSaveable { mutableIntStateOf(3) }
    var isFollowing by rememberSaveable { mutableStateOf(false) }
    var followersCount by rememberSaveable { mutableIntStateOf(1240) }
    var photoTarget by remember { mutableStateOf(PhotoTarget.PROFILE) }
    var nextMessageId by rememberSaveable { mutableIntStateOf(3) }
    var selectedPostImageUri by rememberSaveable { mutableStateOf<String?>(null) }
    var postDescriptionDraft by rememberSaveable { mutableStateOf("") }
    var activePersonId by rememberSaveable { mutableStateOf<Int?>(null) }

    val people = remember {
        mutableStateListOf(
            SocialPerson(1, "Camila Rojas", false),
            SocialPerson(2, "Luis Perez", false),
            SocialPerson(3, "Fernanda Diaz", false)
        )
    }

    val chatsByPerson = remember { mutableStateMapOf<Int, SnapshotStateList<ChatMessage>>() }

    fun chatForPerson(personId: Int, personName: String): SnapshotStateList<ChatMessage> {
        return chatsByPerson.getOrPut(personId) {
            mutableStateListOf(
                ChatMessage(1, "Hola, soy $personName. Escribe cuando quieras.", false)
            )
        }
    }

    val posts = remember { mutableStateListOf<SocialPost>() }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            if (photoTarget == PhotoTarget.PROFILE) {
                profilePhotoUri = it.toString()
            } else {
                selectedPostImageUri = it.toString()
                postDescriptionDraft = ""
            }
        }
    }

    fun publishSelectedPost() {
        val imageUri = selectedPostImageUri ?: return
        val cleanDescription = postDescriptionDraft.trim().ifEmpty {
            "Publicacion sin descripcion"
        }

        posts.add(
            0,
            SocialPost(
                id = nextPostId,
                author = profileName,
                description = cleanDescription,
                imageUri = imageUri,
                likes = 0,
                isLiked = false,
                comments = emptyList()
            )
        )
        nextPostId += 1
        selectedPostImageUri = null
        postDescriptionDraft = ""
    }

    fun cancelSelectedPost() {
        selectedPostImageUri = null
        postDescriptionDraft = ""
    }

    fun toggleLike(postId: Int) {
        val index = posts.indexOfFirst { it.id == postId }
        if (index == -1) return

        val current = posts[index]
        val updated = current.copy(
            isLiked = !current.isLiked,
            likes = if (current.isLiked) current.likes - 1 else current.likes + 1
        )
        posts[index] = updated
    }

    fun addComment(postId: Int, comment: String) {
        val cleanComment = comment.trim()
        if (cleanComment.isEmpty()) return

        val index = posts.indexOfFirst { it.id == postId }
        if (index == -1) return

        val current = posts[index]
        posts[index] = current.copy(comments = current.comments + cleanComment)
    }

    fun toggleFollowPerson(personId: Int) {
        val index = people.indexOfFirst { it.id == personId }
        if (index == -1) return
        val current = people[index]
        people[index] = current.copy(isFollowing = !current.isFollowing)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text(
            text = "Tarjeta de Perfil Real",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { section = AppSection.PROFILE },
                modifier = Modifier.weight(1f)
            ) {
                Text("Perfil y fotos")
            }
            OutlinedButton(
                onClick = {
                    section = AppSection.PEOPLE
                    activePersonId = null
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Personas")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onToggleDarkMode,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isDarkModeEnabled) "Cambiar a modo claro" else "Cambiar a modo oscuro")
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (section) {
            AppSection.PROFILE -> {
                ProfileScreen(
                    profilePhotoUri = profilePhotoUri,
                    posts = posts,
                    onPickProfilePhoto = {
                        photoTarget = PhotoTarget.PROFILE
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onAddPostPhoto = {
                        photoTarget = PhotoTarget.POST
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    isFollowing = isFollowing,
                    followersCount = followersCount,
                    selectedPostImageUri = selectedPostImageUri,
                    postDescriptionDraft = postDescriptionDraft,
                    onPostDescriptionChange = { postDescriptionDraft = it },
                    profileName = profileName,
                    onPublishPost = { publishSelectedPost() },
                    onCancelPostUpload = { cancelSelectedPost() },
                    onLikePost = { postId -> toggleLike(postId) },
                    onCommentPost = { postId, comment -> addComment(postId, comment) },
                    onToggleFollow = {
                        isFollowing = !isFollowing
                        followersCount += if (isFollowing) 1 else -1
                    }
                )
            }

            AppSection.PEOPLE -> {
                if (activePersonId == null) {
                    PeopleScreen(
                        people = people,
                        onToggleFollowPerson = { personId -> toggleFollowPerson(personId) },
                        onOpenChat = { personId -> activePersonId = personId }
                    )
                } else {
                    val person = people.firstOrNull { it.id == activePersonId }
                    if (person != null) {
                        ChatScreen(
                            messages = chatForPerson(person.id, person.name),
                            nextMessageId = nextMessageId,
                            onNextMessageIdChange = { nextMessageId = it },
                            chatTitle = "Chat con ${person.name}",
                            autoReplyName = person.name,
                            onBack = { activePersonId = null },
                            modifier = Modifier
                                .fillMaxSize()
                                .imePadding()
                                .navigationBarsPadding()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    profilePhotoUri: String?,
    posts: List<SocialPost>,
    onPickProfilePhoto: () -> Unit,
    onAddPostPhoto: () -> Unit,
    isFollowing: Boolean,
    followersCount: Int,
    selectedPostImageUri: String?,
    postDescriptionDraft: String,
    onPostDescriptionChange: (String) -> Unit,
    profileName: String,
    onPublishPost: () -> Unit,
    onCancelPostUpload: () -> Unit,
    onLikePost: (Int) -> Unit,
    onCommentPost: (Int, String) -> Unit,
    onToggleFollow: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                ProfileAvatar(
                    imageUri = profilePhotoUri,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .clickable { onPickProfilePhoto() }
                )
            }
        }

        item {
            Text(
                text = "Toca la foto para cambiarla desde galeria",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = "*", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = profileName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Desarrolladora Android y amante del diseno UI.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Ahora con fotos reales y chat funcional.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Seguidores: $followersCount",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (selectedPostImageUri == null) {
                        Text(
                            text = "Primero selecciona una foto. Luego podras escribir la descripcion.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                UriLoadedImage(
                                    imageUri = selectedPostImageUri,
                                    contentDescription = "Vista previa",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = postDescriptionDraft,
                                    onValueChange = onPostDescriptionChange,
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("Descripcion para la nueva foto") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp)
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onPublishPost,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Publicar")
                                    }
                                    OutlinedButton(
                                        onClick = onCancelPostUpload,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Cancelar")
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Button(
                            onClick = onToggleFollow,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFollowing) Color(0xFF0F766E) else MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(if (isFollowing) "Siguiendo" else "Seguir")
                        }
                        OutlinedButton(onClick = {}) { Text("Mensaje") }
                        OutlinedButton(onClick = onAddPostPhoto) { Text("Seleccionar foto") }
                    }
                }
            }
        }

        item {
            Text(
                text = "Feed social",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (posts.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "No hay publicaciones aun. Escribe una descripcion y pulsa 'Seleccionar foto'.",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(posts, key = { it.id }) { post ->
            SocialPostCard(
                post = post,
                onLikePost = { onLikePost(post.id) },
                onCommentPost = { comment -> onCommentPost(post.id, comment) }
            )
        }
    }
}

@Composable
fun PeopleScreen(
    people: List<SocialPerson>,
    onToggleFollowPerson: (Int) -> Unit,
    onOpenChat: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Personas",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        items(people, key = { it.id }) { person ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = person.name.first().toString(),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = person.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )

                    OutlinedButton(onClick = { onToggleFollowPerson(person.id) }) {
                        Text(if (person.isFollowing) "Siguiendo" else "Seguir")
                    }
                    Button(onClick = { onOpenChat(person.id) }) {
                        Text("Chat")
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileAvatar(imageUri: String?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (imageUri != null) {
            UriLoadedImage(
                imageUri = imageUri,
                contentDescription = "Foto de perfil",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            AbstractLogo(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun AbstractLogo(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(scheme.primary, scheme.secondary))),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize(0.72f)
                .clip(CircleShape)
                .background(scheme.tertiary.copy(alpha = 0.9f))
        )
        Box(
            modifier = Modifier
                .fillMaxSize(0.38f)
                .clip(CircleShape)
                .background(scheme.surface)
        )
        Text(
            text = "S",
            color = scheme.onSurface,
            fontWeight = FontWeight.ExtraBold,
            style = MaterialTheme.typography.titleLarge
        )
    }
}

@Composable
fun SocialPostCard(
    post: SocialPost,
    onLikePost: () -> Unit,
    onCommentPost: (String) -> Unit
) {
    var commentDraft by rememberSaveable(post.id) { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = post.author,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary,
                                MaterialTheme.colorScheme.tertiary
                            )
                        )
                    ),
                contentAlignment = Alignment.BottomStart
            ) {
                if (post.imageUri != null) {
                    UriLoadedImage(
                        imageUri = post.imageUri,
                        contentDescription = "Foto de publicacion",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Text(
                    text = "NUEVA HISTORIA",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = post.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onLikePost) {
                    Text(
                        text = if (post.isLiked) "Liked ${post.likes}" else "Like ${post.likes}",
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(text = "Comentarios ${post.comments.size}", fontWeight = FontWeight.Medium)
                Text(text = "Compartir", fontWeight = FontWeight.Medium)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = commentDraft,
                    onValueChange = { commentDraft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Escribe un comentario") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Button(
                    enabled = commentDraft.trim().isNotEmpty(),
                    onClick = {
                        onCommentPost(commentDraft)
                        commentDraft = ""
                    }
                ) {
                    Text("Comentar")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Comentarios",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (post.comments.isEmpty()) {
                        Text(
                            text = "Sin comentarios aun.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        post.comments.forEachIndexed { index, comment ->
                            Text(
                                text = "${index + 1}. $comment",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UriLoadedImage(
    imageUri: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val bitmap = remember(imageUri) {
        runCatching {
            val parsedUri = imageUri.toUri()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, parsedUri)
                ImageDecoder.decodeBitmap(source)
            } else {
                context.contentResolver.openInputStream(parsedUri)?.use { input ->
                    BitmapFactory.decodeStream(input)
                }
            }
        }.getOrNull()
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant))
    }
}

@Composable
fun ChatScreen(
    messages: MutableList<ChatMessage>,
    nextMessageId: Int,
    onNextMessageIdChange: (Int) -> Unit,

    chatTitle: String,
    autoReplyName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun sendMessage() {
        val value = inputText.trim()
        if (value.isEmpty()) return

        messages.add(ChatMessage(nextMessageId, value, true))
        onNextMessageIdChange(nextMessageId + 1)
        inputText = ""

        scope.launch {
            delay(500)
            messages.add(
                ChatMessage(
                    nextMessageId + 1,
                    "$autoReplyName: Recibido '$value'. Te respondo pronto.",
                    false
                )
            )
            onNextMessageIdChange(nextMessageId + 2)
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = onBack) { Text("Volver") }
            Text(
                text = chatTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    ChatBubble(message = message)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Escribe un mensaje") },
                shape = RoundedCornerShape(14.dp)
            )
            Button(onClick = { sendMessage() }) {
                Text("Enviar")
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val bubbleColor = if (message.fromMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (message.fromMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.fromMe) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = bubbleColor,
            modifier = Modifier.fillMaxWidth(0.8f)
        ) {
            Text(
                text = message.text,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                color = textColor
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AppPreview() {
    PracticaLayoutsTheme {
        RealSocialApp(
            isDarkModeEnabled = false,
            onToggleDarkMode = {}
        )
    }
}
