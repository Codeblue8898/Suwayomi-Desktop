package androidx.compose.material.icons.filled

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector

private fun vec(
    name: String,
    block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
): ImageVector =
    materialIcon(name = "Filled.$name") {
        materialPath(pathBuilder = block)
    }

val Icons.Filled.ArrowDownward: ImageVector by lazy {
    vec("ArrowDownward") {
        moveTo(20f, 12f); lineTo(18.59f, 10.59f); lineTo(13f, 16.17f); lineTo(13f, 4f)
        lineTo(11f, 4f); lineTo(11f, 16.17f); lineTo(5.42f, 10.58f); lineTo(4f, 12f)
        lineTo(12f, 20f); close()
    }
}

val Icons.Filled.ArrowUpward: ImageVector by lazy {
    vec("ArrowUpward") {
        moveTo(4f, 12f); lineTo(5.41f, 13.41f); lineTo(11f, 7.83f); lineTo(11f, 20f)
        lineTo(13f, 20f); lineTo(13f, 7.83f); lineTo(18.58f, 13.42f); lineTo(20f, 12f)
        lineTo(12f, 4f); close()
    }
}

val Icons.Filled.Bookmark: ImageVector by lazy {
    vec("Bookmark") {
        moveTo(17f, 3f); lineTo(7f, 3f); curveTo(5.9f, 3f, 5f, 3.9f, 5f, 5f)
        lineTo(5f, 21f); lineTo(12f, 18f); lineTo(19f, 21f); lineTo(19f, 5f)
        curveTo(19f, 3.9f, 18.1f, 3f, 17f, 3f); close()
    }
}

val Icons.Filled.BookmarkBorder: ImageVector by lazy {
    vec("BookmarkBorder") {
        moveTo(17f, 3f); lineTo(7f, 3f); curveTo(5.9f, 3f, 5f, 3.9f, 5f, 5f)
        lineTo(5f, 21f); lineTo(12f, 18f); lineTo(19f, 21f); lineTo(19f, 5f)
        curveTo(19f, 3.9f, 18.1f, 3f, 17f, 3f); close()
        moveTo(17f, 18f); lineTo(12f, 15.82f); lineTo(7f, 18f); lineTo(7f, 5f); lineTo(17f, 5f); close()
    }
}

val Icons.Filled.Category: ImageVector by lazy {
    vec("Category") {
        moveTo(12f, 2f); lineTo(6.5f, 11f); lineTo(17.5f, 11f); close()
        moveTo(17.5f, 13f); curveTo(15.01f, 13f, 13f, 15.01f, 13f, 17.5f)
        curveTo(13f, 19.99f, 15.01f, 22f, 17.5f, 22f); curveTo(19.99f, 22f, 22f, 19.99f, 22f, 17.5f)
        curveTo(22f, 15.01f, 19.99f, 13f, 17.5f, 13f); close()
        moveTo(3f, 13.5f); lineTo(11f, 13.5f); lineTo(11f, 21.5f); lineTo(3f, 21.5f); close()
    }
}

val Icons.Filled.ClearAll: ImageVector by lazy {
    vec("ClearAll") {
        moveTo(5f, 13f); lineTo(19f, 13f); lineTo(19f, 11f); lineTo(5f, 11f); close()
        moveTo(3f, 17f); lineTo(17f, 17f); lineTo(17f, 15f); lineTo(3f, 15f); close()
        moveTo(7f, 7f); lineTo(7f, 9f); lineTo(21f, 9f); lineTo(21f, 7f); close()
    }
}

val Icons.Filled.CloudDownload: ImageVector by lazy {
    vec("CloudDownload") {
        moveTo(19.35f, 10.04f); curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f)
        curveTo(9.11f, 4f, 6.6f, 5.64f, 5.35f, 8.04f); curveTo(2.34f, 8.36f, 0f, 10.91f, 0f, 14f)
        curveTo(0f, 17.31f, 2.69f, 20f, 6f, 20f); lineTo(19f, 20f)
        curveTo(21.76f, 20f, 24f, 17.76f, 24f, 15f); curveTo(24f, 12.36f, 21.95f, 10.22f, 19.35f, 10.04f); close()
        moveTo(17f, 13f); lineTo(12f, 18f); lineTo(7f, 13f); lineTo(10f, 13f); lineTo(10f, 9f)
        lineTo(14f, 9f); lineTo(14f, 13f); close()
    }
}

val Icons.Filled.CollectionsBookmark: ImageVector by lazy {
    vec("CollectionsBookmark") {
        moveTo(4f, 6f); lineTo(2f, 6f); lineTo(2f, 20f); curveTo(2f, 21.1f, 2.9f, 22f, 4f, 22f)
        lineTo(18f, 22f); lineTo(18f, 20f); lineTo(4f, 20f); close()
        moveTo(20f, 2f); lineTo(8f, 2f); curveTo(6.9f, 2f, 6f, 2.9f, 6f, 4f)
        lineTo(6f, 16f); curveTo(6f, 17.1f, 6.9f, 18f, 8f, 18f); lineTo(20f, 18f)
        curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f); lineTo(22f, 4f); curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f); close()
        moveTo(20f, 12f); lineTo(17.5f, 10.5f); lineTo(15f, 12f); lineTo(15f, 4f); lineTo(20f, 4f); close()
    }
}

val Icons.Filled.DoneAll: ImageVector by lazy {
    vec("DoneAll") {
        moveTo(18f, 7f); lineTo(16.59f, 5.59f); lineTo(10.25f, 11.93f); lineTo(11.66f, 13.34f); close()
        moveTo(22.24f, 5.59f); lineTo(11.66f, 16.17f); lineTo(7.48f, 12f); lineTo(6.07f, 13.41f)
        lineTo(11.66f, 19f); lineTo(23.66f, 7f); close()
        moveTo(0.41f, 13.41f); lineTo(6f, 19f); lineTo(7.41f, 17.59f); lineTo(1.83f, 12f); close()
    }
}

val Icons.Filled.Download: ImageVector by lazy {
    vec("Download") {
        moveTo(5f, 20f); lineTo(19f, 20f); lineTo(19f, 18f); lineTo(5f, 18f); close()
        moveTo(19f, 9f); lineTo(15f, 9f); lineTo(15f, 3f); lineTo(9f, 3f); lineTo(9f, 9f)
        lineTo(5f, 9f); lineTo(12f, 16f); close()
    }
}

val Icons.Filled.ExpandLess: ImageVector by lazy {
    vec("ExpandLess") {
        moveTo(12f, 8f); lineTo(6f, 14f); lineTo(7.41f, 15.41f); lineTo(12f, 10.83f)
        lineTo(16.59f, 15.41f); lineTo(18f, 14f); close()
    }
}

val Icons.Filled.ExpandMore: ImageVector by lazy {
    vec("ExpandMore") {
        moveTo(16.59f, 8.59f); lineTo(12f, 13.17f); lineTo(7.41f, 8.59f); lineTo(6f, 10f)
        lineTo(12f, 16f); lineTo(18f, 10f); close()
    }
}

val Icons.Filled.Explore: ImageVector by lazy {
    vec("Explore") {
        moveTo(12f, 10.9f); curveTo(11.39f, 10.9f, 10.9f, 11.39f, 10.9f, 12f)
        curveTo(10.9f, 12.61f, 11.39f, 13.1f, 12f, 13.1f); curveTo(12.61f, 13.1f, 13.1f, 12.61f, 13.1f, 12f)
        curveTo(13.1f, 11.39f, 12.61f, 10.9f, 12f, 10.9f); close()
        moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f); curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
        curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f); curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
        moveTo(14.19f, 14.19f); lineTo(6f, 18f); lineTo(9.81f, 9.81f); lineTo(18f, 6f); close()
    }
}

val Icons.Filled.FilterList: ImageVector by lazy {
    vec("FilterList") {
        moveTo(10f, 18f); lineTo(14f, 18f); lineTo(14f, 16f); lineTo(10f, 16f); close()
        moveTo(3f, 6f); lineTo(3f, 8f); lineTo(21f, 8f); lineTo(21f, 6f); close()
        moveTo(6f, 13f); lineTo(18f, 13f); lineTo(18f, 11f); lineTo(6f, 11f); close()
    }
}

val Icons.Filled.Fullscreen: ImageVector by lazy {
    vec("Fullscreen") {
        moveTo(7f, 14f); lineTo(5f, 14f); lineTo(5f, 19f); lineTo(10f, 19f); lineTo(10f, 17f); lineTo(7f, 17f); close()
        moveTo(5f, 10f); lineTo(7f, 10f); lineTo(7f, 7f); lineTo(10f, 7f); lineTo(10f, 5f); lineTo(5f, 5f); close()
        moveTo(17f, 17f); lineTo(14f, 17f); lineTo(14f, 19f); lineTo(19f, 19f); lineTo(19f, 14f); lineTo(17f, 14f); close()
        moveTo(14f, 5f); lineTo(14f, 7f); lineTo(17f, 7f); lineTo(17f, 10f); lineTo(19f, 10f); lineTo(19f, 5f); close()
    }
}

val Icons.Filled.FullscreenExit: ImageVector by lazy {
    vec("FullscreenExit") {
        moveTo(5f, 16f); lineTo(8f, 16f); lineTo(8f, 19f); lineTo(10f, 19f); lineTo(10f, 14f); lineTo(5f, 14f); close()
        moveTo(8f, 8f); lineTo(5f, 8f); lineTo(5f, 10f); lineTo(10f, 10f); lineTo(10f, 5f); lineTo(8f, 5f); close()
        moveTo(14f, 19f); lineTo(16f, 19f); lineTo(16f, 16f); lineTo(19f, 16f); lineTo(19f, 14f); lineTo(14f, 14f); close()
        moveTo(16f, 8f); lineTo(16f, 5f); lineTo(14f, 5f); lineTo(14f, 10f); lineTo(19f, 10f); lineTo(19f, 8f); close()
    }
}

val Icons.Filled.History: ImageVector by lazy {
    vec("History") {
        moveTo(13f, 3f); curveTo(8.03f, 3f, 4f, 7.03f, 4f, 12f); lineTo(1f, 12f)
        lineTo(4.89f, 15.89f); lineTo(9f, 12f); lineTo(6f, 12f)
        curveTo(6f, 8.13f, 9.13f, 5f, 13f, 5f); curveTo(16.87f, 5f, 20f, 8.13f, 20f, 12f)
        curveTo(20f, 15.87f, 16.87f, 19f, 13f, 19f); curveTo(11.07f, 19f, 9.32f, 18.21f, 8.06f, 16.94f)
        lineTo(6.64f, 18.36f); curveTo(8.27f, 19.99f, 10.51f, 21f, 13f, 21f)
        curveTo(17.97f, 21f, 22f, 16.97f, 22f, 12f); curveTo(22f, 7.03f, 17.97f, 3f, 13f, 3f); close()
        moveTo(12f, 8f); lineTo(12f, 13f); lineTo(16.28f, 15.54f); lineTo(17f, 14.33f)
        lineTo(13.5f, 12.25f); lineTo(13.5f, 8f); close()
    }
}

val Icons.Filled.NewReleases: ImageVector by lazy {
    vec("NewReleases") {
        moveTo(23f, 12f); lineTo(20.56f, 9.22f); lineTo(20.9f, 5.54f); lineTo(17.29f, 4.72f)
        lineTo(15.4f, 1.54f); lineTo(12f, 3f); lineTo(8.6f, 1.54f); lineTo(6.71f, 4.72f)
        lineTo(3.1f, 5.53f); lineTo(3.44f, 9.21f); lineTo(1f, 12f); lineTo(3.44f, 14.78f)
        lineTo(3.1f, 18.47f); lineTo(6.71f, 19.29f); lineTo(8.6f, 22.47f); lineTo(12f, 21f)
        lineTo(15.4f, 22.46f); lineTo(17.29f, 19.28f); lineTo(20.9f, 18.46f); lineTo(20.56f, 14.78f); close()
        moveTo(13f, 17f); lineTo(11f, 17f); lineTo(11f, 15f); lineTo(13f, 15f); close()
        moveTo(13f, 13f); lineTo(11f, 13f); lineTo(11f, 7f); lineTo(13f, 7f); close()
    }
}

val Icons.Filled.Palette: ImageVector by lazy {
    vec("Palette") {
        moveTo(12f, 3f); curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f); curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
        curveTo(12.83f, 21f, 13.5f, 20.33f, 13.5f, 19.5f); curveTo(13.5f, 19.11f, 13.35f, 18.76f, 13.11f, 18.49f)
        curveTo(12.88f, 18.23f, 12.73f, 17.88f, 12.73f, 17.5f); curveTo(12.73f, 16.67f, 13.4f, 16f, 14.23f, 16f)
        lineTo(16f, 16f); curveTo(19.31f, 16f, 22f, 13.31f, 22f, 10f); curveTo(22f, 6.13f, 17.52f, 3f, 12f, 3f); close()
    }
}

val Icons.Filled.Pause: ImageVector by lazy {
    vec("Pause") {
        moveTo(6f, 19f); lineTo(10f, 19f); lineTo(10f, 5f); lineTo(6f, 5f); close()
        moveTo(14f, 5f); lineTo(14f, 19f); lineTo(18f, 19f); lineTo(18f, 5f); close()
    }
}

val Icons.Filled.Public: ImageVector by lazy {
    vec("Public") {
        moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f); curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
        curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f); curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
        moveTo(11f, 19.93f); curveTo(7.05f, 19.44f, 4f, 16.08f, 4f, 12f); curveTo(4f, 11.38f, 4.08f, 10.79f, 4.21f, 10.21f)
        lineTo(9f, 15f); lineTo(9f, 16f); curveTo(9f, 17.1f, 9.9f, 18f, 11f, 18f); close()
        moveTo(17.9f, 17.39f); curveTo(17.64f, 16.58f, 16.9f, 16f, 16f, 16f); lineTo(15f, 16f)
        lineTo(15f, 13f); curveTo(15f, 12.45f, 14.55f, 12f, 14f, 12f); lineTo(8f, 12f)
        lineTo(8f, 10f); lineTo(10f, 10f); curveTo(10.55f, 10f, 11f, 9.55f, 11f, 9f); lineTo(11f, 7f)
        lineTo(13f, 7f); curveTo(14.1f, 7f, 15f, 6.1f, 15f, 5f); lineTo(15f, 4.59f)
        curveTo(17.93f, 5.78f, 20f, 8.65f, 20f, 12f); curveTo(20f, 14.08f, 19.2f, 15.97f, 17.9f, 17.39f); close()
    }
}

val Icons.Filled.Stop: ImageVector by lazy {
    vec("Stop") {
        moveTo(6f, 6f); lineTo(18f, 6f); lineTo(18f, 18f); lineTo(6f, 18f); close()
    }
}

val Icons.Filled.Storage: ImageVector by lazy {
    vec("Storage") {
        moveTo(2f, 20f); lineTo(22f, 20f); lineTo(22f, 16f); lineTo(2f, 16f); close()
        moveTo(4f, 17f); lineTo(6f, 17f); lineTo(6f, 19f); lineTo(4f, 19f); close()
        moveTo(2f, 4f); lineTo(2f, 8f); lineTo(22f, 8f); lineTo(22f, 4f); close()
        moveTo(6f, 7f); lineTo(4f, 7f); lineTo(4f, 5f); lineTo(6f, 5f); close()
        moveTo(2f, 14f); lineTo(22f, 14f); lineTo(22f, 10f); lineTo(2f, 10f); close()
        moveTo(4f, 11f); lineTo(6f, 11f); lineTo(6f, 13f); lineTo(4f, 13f); close()
    }
}

val Icons.Filled.SwapHoriz: ImageVector by lazy {
    vec("SwapHoriz") {
        moveTo(6.99f, 11f); lineTo(3f, 15f); lineTo(6.99f, 19f); lineTo(6.99f, 16f); lineTo(14f, 16f)
        lineTo(14f, 14f); lineTo(6.99f, 14f); close()
        moveTo(21f, 9f); lineTo(17.01f, 5f); lineTo(17.01f, 8f); lineTo(10f, 8f); lineTo(10f, 10f)
        lineTo(17.01f, 10f); lineTo(17.01f, 13f); close()
    }
}

val Icons.Filled.Sync: ImageVector by lazy {
    vec("Sync") {
        moveTo(12f, 4f); lineTo(12f, 1f); lineTo(8f, 5f); lineTo(12f, 9f); lineTo(12f, 6f)
        curveTo(15.31f, 6f, 18f, 8.69f, 18f, 12f); curveTo(18f, 13.01f, 17.75f, 13.97f, 17.3f, 14.8f)
        lineTo(18.76f, 16.26f); curveTo(19.54f, 15.03f, 20f, 13.57f, 20f, 12f)
        curveTo(20f, 7.58f, 16.42f, 4f, 12f, 4f); close()
        moveTo(12f, 18f); curveTo(8.69f, 18f, 6f, 15.31f, 6f, 12f); curveTo(6f, 10.99f, 6.25f, 10.03f, 6.7f, 9.2f)
        lineTo(5.24f, 7.74f); curveTo(4.46f, 8.97f, 4f, 10.43f, 4f, 12f)
        curveTo(4f, 16.42f, 7.58f, 20f, 12f, 20f); lineTo(12f, 23f); lineTo(16f, 19f); lineTo(12f, 15f); close()
    }
}

val Icons.Filled.Tune: ImageVector by lazy {
    vec("Tune") {
        moveTo(3f, 17f); lineTo(3f, 19f); lineTo(9f, 19f); lineTo(9f, 17f); close()
        moveTo(3f, 5f); lineTo(3f, 7f); lineTo(13f, 7f); lineTo(13f, 5f); close()
        moveTo(13f, 21f); lineTo(13f, 19f); lineTo(21f, 19f); lineTo(21f, 17f); lineTo(13f, 17f); lineTo(13f, 15f); lineTo(11f, 15f); lineTo(11f, 21f); close()
        moveTo(7f, 9f); lineTo(7f, 11f); lineTo(3f, 11f); lineTo(3f, 13f); lineTo(7f, 13f); lineTo(7f, 15f); lineTo(9f, 15f); lineTo(9f, 9f); close()
        moveTo(21f, 13f); lineTo(21f, 11f); lineTo(11f, 11f); lineTo(11f, 13f); close()
        moveTo(15f, 9f); lineTo(17f, 9f); lineTo(17f, 7f); lineTo(21f, 7f); lineTo(21f, 5f); lineTo(17f, 5f); lineTo(17f, 3f); lineTo(15f, 3f); close()
    }
}

val Icons.Filled.ZoomIn: ImageVector by lazy {
    vec("ZoomIn") {
        moveTo(15.5f, 14f); lineTo(14.71f, 14f); lineTo(14.43f, 13.73f)
        curveTo(15.41f, 12.59f, 16f, 11.11f, 16f, 9.5f); curveTo(16f, 5.91f, 13.09f, 3f, 9.5f, 3f)
        curveTo(5.91f, 3f, 3f, 5.91f, 3f, 9.5f); curveTo(3f, 13.09f, 5.91f, 16f, 9.5f, 16f)
        curveTo(11.11f, 16f, 12.59f, 15.41f, 13.73f, 14.43f); lineTo(14f, 14.71f); lineTo(14f, 15.5f)
        lineTo(19f, 20.49f); lineTo(20.49f, 19f); close()
        moveTo(9.5f, 14f); curveTo(7.01f, 14f, 5f, 11.99f, 5f, 9.5f); curveTo(5f, 7.01f, 7.01f, 5f, 9.5f, 5f)
        curveTo(11.99f, 5f, 14f, 7.01f, 14f, 9.5f); curveTo(14f, 11.99f, 11.99f, 14f, 9.5f, 14f); close()
        moveTo(12f, 10f); lineTo(10f, 10f); lineTo(10f, 12f); lineTo(9f, 12f); lineTo(9f, 10f)
        lineTo(7f, 10f); lineTo(7f, 9f); lineTo(9f, 9f); lineTo(9f, 7f); lineTo(10f, 7f); lineTo(10f, 9f); lineTo(12f, 9f); close()
    }
}

val Icons.Filled.ZoomOut: ImageVector by lazy {
    vec("ZoomOut") {
        moveTo(15.5f, 14f); lineTo(14.71f, 14f); lineTo(14.43f, 13.73f)
        curveTo(15.41f, 12.59f, 16f, 11.11f, 16f, 9.5f); curveTo(16f, 5.91f, 13.09f, 3f, 9.5f, 3f)
        curveTo(5.91f, 3f, 3f, 5.91f, 3f, 9.5f); curveTo(3f, 13.09f, 5.91f, 16f, 9.5f, 16f)
        curveTo(11.11f, 16f, 12.59f, 15.41f, 13.73f, 14.43f); lineTo(14f, 14.71f); lineTo(14f, 15.5f)
        lineTo(19f, 20.49f); lineTo(20.49f, 19f); close()
        moveTo(9.5f, 14f); curveTo(7.01f, 14f, 5f, 11.99f, 5f, 9.5f); curveTo(5f, 7.01f, 7.01f, 5f, 9.5f, 5f)
        curveTo(11.99f, 5f, 14f, 7.01f, 14f, 9.5f); curveTo(14f, 11.99f, 11.99f, 14f, 9.5f, 14f); close()
        moveTo(7f, 9f); lineTo(12f, 9f); lineTo(12f, 10f); lineTo(7f, 10f); close()
    }
}
