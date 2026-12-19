package app.notekea.core.presentation.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.StringPatterns
import com.composables.icons.lucide.ArrowDown
import com.composables.icons.lucide.ArrowDownAZ
import com.composables.icons.lucide.ArrowUp
import com.composables.icons.lucide.ArrowUpDown
import com.composables.icons.lucide.Binary
import com.composables.icons.lucide.Bold
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Braces
import com.composables.icons.lucide.Bug
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.ChevronsDownUp
import com.composables.icons.lucide.ChevronsUpDown
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.CircleDot
import com.composables.icons.lucide.CircleQuestionMark
import com.composables.icons.lucide.ClipboardList
import com.composables.icons.lucide.ClockArrowDown
import com.composables.icons.lucide.CloudAlert
import com.composables.icons.lucide.CloudCheck
import com.composables.icons.lucide.CloudOff
import com.composables.icons.lucide.CloudSync
import com.composables.icons.lucide.CloudUpload
import com.composables.icons.lucide.Code
import com.composables.icons.lucide.Columns3
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Cpu
import com.composables.icons.lucide.Ellipsis
import com.composables.icons.lucide.Eraser
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.File
import com.composables.icons.lucide.FileImage
import com.composables.icons.lucide.FilePlay
import com.composables.icons.lucide.FilePlus
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.FileX
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.FoldVertical
import com.composables.icons.lucide.Folder
import com.composables.icons.lucide.FolderOpen
import com.composables.icons.lucide.FolderPlus
import com.composables.icons.lucide.FolderSearch
import com.composables.icons.lucide.FolderTree
import com.composables.icons.lucide.Funnel
import com.composables.icons.lucide.GitCompare
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.GraduationCap
import com.composables.icons.lucide.Hash
import com.composables.icons.lucide.Heading
import com.composables.icons.lucide.Highlighter
import com.composables.icons.lucide.House
import com.composables.icons.lucide.ImagePlus
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Italic
import com.composables.icons.lucide.Keyboard
import com.composables.icons.lucide.LayoutTemplate
import com.composables.icons.lucide.Library
import com.composables.icons.lucide.Lightbulb
import com.composables.icons.lucide.Link
import com.composables.icons.lucide.Link2
import com.composables.icons.lucide.List
import com.composables.icons.lucide.ListChecks
import com.composables.icons.lucide.ListOrdered
import com.composables.icons.lucide.ListTodo
import com.composables.icons.lucide.ListTree
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Maximize
import com.composables.icons.lucide.MessageSquareQuote
import com.composables.icons.lucide.MessagesSquare
import com.composables.icons.lucide.Minimize
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Monitor
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.Network
import com.composables.icons.lucide.Palette
import com.composables.icons.lucide.PanelBottom
import com.composables.icons.lucide.PanelLeft
import com.composables.icons.lucide.PanelLeftClose
import com.composables.icons.lucide.PanelRight
import com.composables.icons.lucide.PanelTop
import com.composables.icons.lucide.Paperclip
import com.composables.icons.lucide.Pause
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Quote
import com.composables.icons.lucide.Redo2
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Replace
import com.composables.icons.lucide.Scaling
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.SearchX
import com.composables.icons.lucide.SendHorizontal
import com.composables.icons.lucide.SeparatorHorizontal
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Shapes
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.Square
import com.composables.icons.lucide.SquareArrowOutUpRight
import com.composables.icons.lucide.SquareCheck
import com.composables.icons.lucide.SquareCode
import com.composables.icons.lucide.SquareKanban
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.StickyNote
import com.composables.icons.lucide.Strikethrough
import com.composables.icons.lucide.Sun
import com.composables.icons.lucide.Table
import com.composables.icons.lucide.TableColumnsSplit
import com.composables.icons.lucide.TableProperties
import com.composables.icons.lucide.TableRowsSplit
import com.composables.icons.lucide.TextAlignCenter
import com.composables.icons.lucide.TextAlignEnd
import com.composables.icons.lucide.TextAlignStart
import com.composables.icons.lucide.TextQuote
import com.composables.icons.lucide.TextSearch
import com.composables.icons.lucide.ThumbsDown
import com.composables.icons.lucide.ThumbsUp
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.TriangleAlert
import com.composables.icons.lucide.Type
import com.composables.icons.lucide.Undo2
import com.composables.icons.lucide.Video
import com.composables.icons.lucide.Volume2
import com.composables.icons.lucide.VolumeX
import com.composables.icons.lucide.Workflow
import com.composables.icons.lucide.X
import com.composables.icons.lucide.Zap
import com.composables.icons.lucide.ZoomIn

/**
 * Every icon of the app, named by what it means rather than how it looks, so a screen asks for [NewNote] and the
 * glyph can change here alone. They come from Lucide, the set Obsidian users already know (`LIBRARIES.md` §2).
 */
object NotekeaIcons {
    private const val BOOKMARKED_NAME = "Bookmarked"
    private const val ICON_SIZE_DP = 24
    private const val ICON_VIEWPORT = 24f
    private const val STAR_STROKE = 2f
    private val STAR_PATH = listOf(
        "M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.123 2.123 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904",
        "l-3.736 3.638a2.123 2.123 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.122 2.122 0 0 0-1.973 0",
        "L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.122 2.122 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906",
        "l5.165-.755a2.122 2.122 0 0 0 1.597-1.16z"
    ).joinToString(separator = StringPatterns.EMPTY)

    val AddRow: ImageVector get() = Lucide.Plus
    val AttachFile: ImageVector get() = Lucide.ImagePlus
    val Attachment: ImageVector get() = Lucide.Paperclip
    val Bookmark: ImageVector get() = Lucide.Star

    /** The bookmark star filled, for what is bookmarked: Lucide's star drawn with a fill. */
    val Bookmarked: ImageVector by lazy {
        ImageVector
            .Builder(
                name = BOOKMARKED_NAME,
                defaultWidth = ICON_SIZE_DP.dp,
                defaultHeight = ICON_SIZE_DP.dp,
                viewportWidth = ICON_VIEWPORT,
                viewportHeight = ICON_VIEWPORT
            )
            .addPath(
                pathData = addPathNodes(pathStr = STAR_PATH),
                fill = SolidColor(value = Color.Black),
                stroke = SolidColor(value = Color.Black),
                strokeLineWidth = STAR_STROKE,
                strokeLineJoin = StrokeJoin.Round
            )
            .build()
    }
    val Bold: ImageVector get() = Lucide.Bold
    val BulletList: ImageVector get() = Lucide.List
    val Calendar: ImageVector get() = Lucide.Calendar
    val Callout: ImageVector get() = Lucide.MessageSquareQuote
    val CalloutAbstract: ImageVector get() = Lucide.ClipboardList
    val CalloutBug: ImageVector get() = Lucide.Bug
    val CalloutDanger: ImageVector get() = Lucide.Zap
    val CalloutExample: ImageVector get() = Lucide.List
    val CalloutFailure: ImageVector get() = Lucide.X
    val CalloutInfo: ImageVector get() = Lucide.Info
    val CalloutNote: ImageVector get() = Lucide.Pencil
    val CalloutQuestion: ImageVector get() = Lucide.CircleQuestionMark
    val CalloutQuote: ImageVector get() = Lucide.Quote
    val CalloutSuccess: ImageVector get() = Lucide.Check
    val CalloutTip: ImageVector get() = Lucide.Flame
    val CalloutTodo: ImageVector get() = Lucide.CircleCheck
    val CalloutWarning: ImageVector get() = Lucide.TriangleAlert
    val Checked: ImageVector get() = Lucide.Check
    val Checklist: ImageVector get() = Lucide.ListTodo
    val Close: ImageVector get() = Lucide.X
    val CodeBlock: ImageVector get() = Lucide.SquareCode
    val InlineCode: ImageVector get() = Lucide.Code
    val Highlight: ImageVector get() = Lucide.Highlighter
    val Strikethrough: ImageVector get() = Lucide.Strikethrough
    val OpenFile: ImageVector get() = Lucide.SquareArrowOutUpRight
    val ReplaceFile: ImageVector get() = Lucide.Replace
    val Width: ImageVector get() = Lucide.Scaling
    val Collapse: ImageVector get() = Lucide.ChevronDown
    val Dropdown: ImageVector get() = Lucide.ChevronDown
    val PopUp: ImageVector get() = Lucide.ChevronsUpDown
    val CollapseAll: ImageVector get() = Lucide.ChevronsDownUp
    val Delete: ImageVector get() = Lucide.Trash2
    val Divider: ImageVector get() = Lucide.SeparatorHorizontal

    /** The choice others start at, such as the status new notes get: the filled star. */
    val StartChoice: ImageVector get() = Bookmarked

    val Expand: ImageVector get() = Lucide.ChevronRight
    val ExpandAll: ImageVector get() = Lucide.ChevronsUpDown
    val About: ImageVector get() = Lucide.Info
    val FeatureAi: ImageVector get() = Lucide.Sparkles
    val FeatureMarkdown: ImageVector get() = Lucide.FileText
    val FeatureObsidian: ImageVector get() = Lucide.BookOpen
    val FeaturePrivate: ImageVector get() = Lucide.ShieldCheck
    val Files: ImageVector get() = Lucide.FolderTree
    val Graph: ImageVector get() = Lucide.Network
    val Find: ImageVector get() = Lucide.Search
    val FindNext: ImageVector get() = Lucide.ArrowDown
    val FindPrevious: ImageVector get() = Lucide.ArrowUp
    val ImageFile: ImageVector get() = Lucide.FileImage
    val MediaFile: ImageVector get() = Lucide.FilePlay
    val Pause: ImageVector get() = Lucide.Pause
    val Play: ImageVector get() = Lucide.Play
    val Refresh: ImageVector get() = Lucide.RefreshCw
    val VideoFullscreen: ImageVector get() = Lucide.Maximize
    val VideoFullscreenExit: ImageVector get() = Lucide.Minimize
    val VideoMuted: ImageVector get() = Lucide.VolumeX
    val VideoVolume: ImageVector get() = Lucide.Volume2
    val Minimize: ImageVector get() = Lucide.Minus
    val Folder: ImageVector get() = Lucide.Folder
    val Home: ImageVector get() = Lucide.House
    val FolderOpen: ImageVector get() = Lucide.FolderOpen
    val Heading: ImageVector get() = Lucide.Heading
    val Chat: ImageVector get() = Lucide.MessagesSquare
    val ChatAnswer: ImageVector get() = Lucide.Sparkles
    val ChatNotFound: ImageVector get() = Lucide.SearchX
    val ChatClear: ImageVector get() = Lucide.Eraser
    val ChatCopy: ImageVector get() = Lucide.Copy
    val Duplicate: ImageVector get() = Lucide.Copy
    val ChatCompact: ImageVector get() = Lucide.FoldVertical
    val ChatError: ImageVector get() = Lucide.CircleAlert
    val ChatGood: ImageVector get() = Lucide.ThumbsUp
    val ChatBad: ImageVector get() = Lucide.ThumbsDown
    val Study: ImageVector get() = Lucide.GraduationCap
    val Chart: ImageVector get() = Lucide.Workflow
    val Suggestions: ImageVector get() = Lucide.Lightbulb
    val Undo: ImageVector get() = Lucide.Undo2
    val Redo: ImageVector get() = Lucide.Redo2
    val Shapes: ImageVector get() = Lucide.Shapes
    val ChartSticky: ImageVector get() = Lucide.StickyNote
    val Clip: ImageVector get() = Lucide.Globe
    val SyncUpToDate: ImageVector get() = Lucide.CloudCheck
    val Syncing: ImageVector get() = Lucide.CloudSync
    val SyncPending: ImageVector get() = Lucide.CloudUpload
    val SyncOffline: ImageVector get() = Lucide.CloudOff
    val SyncProblem: ImageVector get() = Lucide.CloudAlert
    val SyncConflict: ImageVector get() = Lucide.GitCompare
    val ChatModel: ImageVector get() = Lucide.Cpu
    val Send: ImageVector get() = Lucide.SendHorizontal
    val Stop: ImageVector get() = Lucide.Square
    val Video: ImageVector get() = Lucide.Video
    val Inspector: ImageVector get() = Lucide.Info
    val InfoModified: ImageVector get() = Lucide.Pencil
    val HideSidebar: ImageVector get() = Lucide.PanelLeftClose
    val Italic: ImageVector get() = Lucide.Italic
    val Locate: ImageVector get() = Lucide.FolderSearch
    val ModeDark: ImageVector get() = Lucide.Moon
    val ModeLight: ImageVector get() = Lucide.Sun
    val ModeSystem: ImageVector get() = Lucide.Monitor
    val MissingFile: ImageVector get() = Lucide.FileX
    val More: ImageVector get() = Lucide.Ellipsis
    val NewFolder: ImageVector get() = Lucide.FolderPlus
    val NewNote: ImageVector get() = Lucide.FilePlus
    val NewTab: ImageVector get() = Lucide.Plus
    val NextDay: ImageVector get() = Lucide.ChevronRight
    val NextMonth: ImageVector get() = Lucide.ChevronRight
    val Note: ImageVector get() = Lucide.FileText
    val OtherFile: ImageVector get() = Lucide.File
    val NoteLink: ImageVector get() = Lucide.Link
    val NumberedList: ImageVector get() = Lucide.ListOrdered
    val Outline: ImageVector get() = Lucide.ListTree
    val PreviousDay: ImageVector get() = Lucide.ChevronLeft
    val PreviousMonth: ImageVector get() = Lucide.ChevronLeft
    val Properties: ImageVector get() = Lucide.SlidersHorizontal
    val PropertyCheckbox: ImageVector get() = Lucide.SquareCheck
    val PropertyDate: ImageVector get() = Lucide.Calendar
    val PropertyList: ImageVector get() = Lucide.List
    val PropertyNumber: ImageVector get() = Lucide.Binary
    val PropertyOther: ImageVector get() = Lucide.Braces
    val PropertyStatus: ImageVector get() = Lucide.CircleDot
    val Source: ImageVector get() = Lucide.Code
    val PropertyText: ImageVector get() = Lucide.Type
    val Quote: ImageVector get() = Lucide.TextQuote
    val Rename: ImageVector get() = Lucide.Pencil
    val Reveal: ImageVector get() = Lucide.SquareArrowOutUpRight
    val SearchNotes: ImageVector get() = Lucide.TextSearch
    val SidePanel: ImageVector get() = Lucide.PanelRight
    val RemoveRow: ImageVector get() = Lucide.Minus
    val Settings: ImageVector get() = Lucide.Settings
    val SettingsAppearance: ImageVector get() = Lucide.Palette
    val SettingsEditor: ImageVector get() = Lucide.Type
    val SettingsShortcuts: ImageVector get() = Lucide.Keyboard
    val OnboardingPrivate: ImageVector get() = Lucide.Lock
    val OnboardingRelated: ImageVector get() = Lucide.Link2
    val OnboardingAsk: ImageVector get() = Lucide.MessageSquareQuote
    val NewVault: ImageVector get() = Lucide.FolderPlus
    val SampleVault: ImageVector get() = Lucide.BookOpen
    val SwitchVault: ImageVector get() = Lucide.Library
    val SortByModified: ImageVector get() = Lucide.ClockArrowDown
    val SortByName: ImageVector get() = Lucide.ArrowDownAZ
    val Table: ImageVector get() = Lucide.Table
    val AlignCenter: ImageVector get() = Lucide.TextAlignCenter
    val AlignLeft: ImageVector get() = Lucide.TextAlignStart
    val AlignRight: ImageVector get() = Lucide.TextAlignEnd
    val ColumnLeft: ImageVector get() = Lucide.PanelLeft
    val ColumnRight: ImageVector get() = Lucide.PanelRight
    val DeleteColumn: ImageVector get() = Lucide.TableColumnsSplit
    val DeleteRow: ImageVector get() = Lucide.TableRowsSplit
    val RowAbove: ImageVector get() = Lucide.PanelTop
    val RowBelow: ImageVector get() = Lucide.PanelBottom
    val QueryColumns: ImageVector get() = Lucide.Columns3
    val QuerySave: ImageVector get() = Lucide.FilePlus
    val QuerySort: ImageVector get() = Lucide.ArrowUpDown
    val QuerySortAscending: ImageVector get() = Lucide.ChevronUp
    val QuerySortDescending: ImageVector get() = Lucide.ChevronDown
    val Tasks: ImageVector get() = Lucide.ListChecks
    val TasksShowDone: ImageVector get() = Lucide.Eye
    val Query: ImageVector get() = Lucide.TableProperties
    val Kanban: ImageVector get() = Lucide.SquareKanban
    val QueryFilters: ImageVector get() = Lucide.Funnel
    val Today: ImageVector get() = Lucide.CalendarDays
    val Tag: ImageVector get() = Lucide.Hash
    val Template: ImageVector get() = Lucide.LayoutTemplate
    val WebLink: ImageVector get() = Lucide.Globe
    val Zoom: ImageVector get() = Lucide.ZoomIn
}
