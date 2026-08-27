package com.voxel.launcher3;

import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import com.voxel.launcher3.CellLayout;
import com.voxel.launcher3.util.FocusLogic;
import is.shortcut.R;

/* loaded from: classes.dex */
public class FocusHelper {

    public static class PagedFolderKeyEventListener implements View.OnKeyListener {
        private final Folder mFolder;

        public PagedFolderKeyEventListener(Folder folder) {
            this.mFolder = folder;
        }

        @Override // android.view.View.OnKeyListener
        public boolean onKey(View view, int i, KeyEvent keyEvent) {
            boolean shouldConsume = FocusLogic.shouldConsume(i);
            if (keyEvent.getAction() == 1) {
                return shouldConsume;
            }
            if (!(view.getParent() instanceof ShortcutAndWidgetContainer)) {
                if (LauncherAppState.isDogfoodBuild()) {
                    throw new IllegalStateException("Parent of the focused item is not supported.");
                }
                return false;
            }
            ShortcutAndWidgetContainer shortcutAndWidgetContainer = (ShortcutAndWidgetContainer) view.getParent();
            CellLayout cellLayout = (CellLayout) shortcutAndWidgetContainer.getParent();
            int countX = cellLayout.getCountX();
            int countY = cellLayout.getCountY();
            int indexOfChild = shortcutAndWidgetContainer.indexOfChild(view);
            FolderPagedView folderPagedView = (FolderPagedView) cellLayout.getParent();
            int indexOfChild2 = folderPagedView.indexOfChild(cellLayout);
            int handleKeyEvent = FocusLogic.handleKeyEvent(i, countX, countY, FocusLogic.createSparseMatrix(cellLayout), indexOfChild, indexOfChild2, folderPagedView.getPageCount(), Utilities.isRtl(view.getResources()));
            if (handleKeyEvent == -1) {
                handleNoopKey(i, view);
                return shouldConsume;
            }
            View view2 = null;
            switch (handleKeyEvent) {
                case -10:
                case -9:
                    int i2 = indexOfChild2 + 1;
                    ShortcutAndWidgetContainer cellLayoutChildrenForIndex = FocusHelper.getCellLayoutChildrenForIndex(folderPagedView, i2);
                    if (cellLayoutChildrenForIndex != null) {
                        folderPagedView.snapToPage(i2);
                        view2 = FocusLogic.getAdjacentChildInNextPage(cellLayoutChildrenForIndex, view, handleKeyEvent);
                        break;
                    }
                    break;
                case -8:
                    int i3 = indexOfChild2 + 1;
                    ShortcutAndWidgetContainer cellLayoutChildrenForIndex2 = FocusHelper.getCellLayoutChildrenForIndex(folderPagedView, i3);
                    if (cellLayoutChildrenForIndex2 != null) {
                        folderPagedView.snapToPage(i3);
                        view2 = cellLayoutChildrenForIndex2.getChildAt(0, 0);
                        break;
                    }
                    break;
                case -7:
                    view2 = folderPagedView.getLastItem();
                    break;
                case -6:
                    view2 = cellLayout.getChildAt(0, 0);
                    break;
                case -5:
                case -2:
                    int i4 = indexOfChild2 - 1;
                    ShortcutAndWidgetContainer cellLayoutChildrenForIndex3 = FocusHelper.getCellLayoutChildrenForIndex(folderPagedView, i4);
                    if (cellLayoutChildrenForIndex3 != null) {
                        int i5 = ((CellLayout.LayoutParams) view.getLayoutParams()).cellY;
                        folderPagedView.snapToPage(i4);
                        view2 = cellLayoutChildrenForIndex3.getChildAt((handleKeyEvent == -5) ^ cellLayoutChildrenForIndex3.invertLayoutHorizontally() ? 0 : countX - 1, i5);
                        break;
                    }
                    break;
                case -4:
                    int i6 = indexOfChild2 - 1;
                    ShortcutAndWidgetContainer cellLayoutChildrenForIndex4 = FocusHelper.getCellLayoutChildrenForIndex(folderPagedView, i6);
                    if (cellLayoutChildrenForIndex4 != null) {
                        folderPagedView.snapToPage(i6);
                        view2 = cellLayoutChildrenForIndex4.getChildAt(countX - 1, countY - 1);
                        break;
                    }
                    break;
                case -3:
                    int i7 = indexOfChild2 - 1;
                    ShortcutAndWidgetContainer cellLayoutChildrenForIndex5 = FocusHelper.getCellLayoutChildrenForIndex(folderPagedView, i7);
                    if (cellLayoutChildrenForIndex5 != null) {
                        folderPagedView.snapToPage(i7);
                        view2 = cellLayoutChildrenForIndex5.getChildAt(0, 0);
                        break;
                    }
                    break;
                default:
                    view2 = shortcutAndWidgetContainer.getChildAt(handleKeyEvent);
                    break;
            }
            if (view2 != null) {
                view2.requestFocus();
                FocusHelper.playSoundEffect(i, view);
            } else {
                handleNoopKey(i, view);
            }
            return shouldConsume;
        }

        public void handleNoopKey(int i, View view) {
            if (i == 20) {
                this.mFolder.mFolderName.requestFocus();
                FocusHelper.playSoundEffect(i, view);
            }
        }
    }

    static boolean handleHotseatButtonKeyEvent(View view, int i, KeyEvent keyEvent) {
        int countX;
        int countY;
        int i2;
        int i3 = i;
        boolean shouldConsume = FocusLogic.shouldConsume(i);
        if (keyEvent.getAction() == 1 || !shouldConsume) {
            return shouldConsume;
        }
        DeviceProfile deviceProfile = LauncherAppState.getInstance().getDynamicGrid().getDeviceProfile();
        ShortcutAndWidgetContainer shortcutAndWidgetContainer = (ShortcutAndWidgetContainer) view.getParent();
        CellLayout cellLayout = (CellLayout) shortcutAndWidgetContainer.getParent();
        Workspace workspace = (Workspace) view.getRootView().findViewById(R.id.workspace);
        int nextPage = workspace.getNextPage();
        int childCount = workspace.getChildCount();
        int indexOfChild = shortcutAndWidgetContainer.indexOfChild(view);
        int i4 = ((CellLayout.LayoutParams) cellLayout.getShortcutsAndWidgets().getChildAt(indexOfChild).getLayoutParams()).cellX;
        CellLayout cellLayout2 = (CellLayout) workspace.getChildAt(nextPage);
        if (cellLayout2 == null) {
            return shouldConsume;
        }
        ShortcutAndWidgetContainer shortcutsAndWidgets = cellLayout2.getShortcutsAndWidgets();
        View view2 = null;
        int[][] iArr = (int[][]) null;
        if (i3 == 19 && !deviceProfile.isVerticalBarLayout()) {
            int[][] createSparseMatrix = FocusLogic.createSparseMatrix(cellLayout2, cellLayout, true, deviceProfile.hotseatAllAppsRank, i4 == deviceProfile.hotseatAllAppsRank);
            int childCount2 = indexOfChild + shortcutsAndWidgets.getChildCount();
            int countX2 = cellLayout2.getCountX();
            iArr = createSparseMatrix;
            i2 = childCount2;
            countY = cellLayout2.getCountY() + cellLayout.getCountY();
            countX = countX2;
            shortcutAndWidgetContainer = shortcutsAndWidgets;
        } else if (i3 == 21 && deviceProfile.isVerticalBarLayout()) {
            int[][] createSparseMatrix2 = FocusLogic.createSparseMatrix(cellLayout2, cellLayout, false, deviceProfile.hotseatAllAppsRank, i4 == deviceProfile.hotseatAllAppsRank);
            int childCount3 = indexOfChild + shortcutsAndWidgets.getChildCount();
            iArr = createSparseMatrix2;
            countX = cellLayout2.getCountX() + cellLayout.getCountX();
            countY = cellLayout2.getCountY();
            i2 = childCount3;
            shortcutAndWidgetContainer = shortcutsAndWidgets;
        } else if (i3 == 22 && deviceProfile.isVerticalBarLayout()) {
            i3 = 93;
            i2 = indexOfChild;
            shortcutAndWidgetContainer = null;
            countX = -1;
            countY = -1;
        } else {
            int[][] createSparseMatrix3 = FocusLogic.createSparseMatrix(cellLayout);
            countX = cellLayout.getCountX();
            iArr = createSparseMatrix3;
            countY = cellLayout.getCountY();
            i2 = indexOfChild;
        }
        int handleKeyEvent = FocusLogic.handleKeyEvent(i3, countX, countY, iArr, i2, nextPage, childCount, Utilities.isRtl(view.getResources()));
        if (handleKeyEvent == -8) {
            int i5 = nextPage + 1;
            shortcutAndWidgetContainer = getCellLayoutChildrenForIndex(workspace, i5);
            view2 = shortcutAndWidgetContainer.getChildAt(0);
            workspace.snapToPage(i5);
        }
        if (shortcutAndWidgetContainer == shortcutsAndWidgets && handleKeyEvent >= shortcutsAndWidgets.getChildCount()) {
            handleKeyEvent -= shortcutsAndWidgets.getChildCount();
        }
        if (shortcutAndWidgetContainer != null) {
            if (view2 == null && handleKeyEvent >= 0) {
                view2 = shortcutAndWidgetContainer.getChildAt(handleKeyEvent);
            }
            if (view2 != null) {
                view2.requestFocus();
                playSoundEffect(i3, view);
            }
        }
        return shouldConsume;
    }

    static boolean handleIconKeyEvent(View view, int i, KeyEvent keyEvent) {
        int i2;
        int i3;
        int[][] createSparseMatrix;
        View childAt;
        boolean shouldConsume = FocusLogic.shouldConsume(i);
        if (keyEvent.getAction() == 1 || !shouldConsume) {
            return shouldConsume;
        }
        DeviceProfile deviceProfile = LauncherAppState.getInstance().getDynamicGrid().getDeviceProfile();
        ShortcutAndWidgetContainer shortcutAndWidgetContainer = (ShortcutAndWidgetContainer) view.getParent();
        CellLayout cellLayout = (CellLayout) shortcutAndWidgetContainer.getParent();
        Workspace workspace = (Workspace) cellLayout.getParent();
        ViewGroup viewGroup = (ViewGroup) workspace.getParent();
        ViewGroup viewGroup2 = (ViewGroup) viewGroup.findViewById(R.id.search_drop_target_bar);
        Hotseat hotseat = (Hotseat) viewGroup.findViewById(R.id.hotseat);
        int indexOfChild = shortcutAndWidgetContainer.indexOfChild(view);
        int indexOfChild2 = workspace.indexOfChild(cellLayout);
        int childCount = workspace.getChildCount();
        int countX = cellLayout.getCountX();
        int countY = cellLayout.getCountY();
        CellLayout layout = hotseat.getLayout();
        ShortcutAndWidgetContainer shortcutsAndWidgets = layout.getShortcutsAndWidgets();
        if (i == 20 && !deviceProfile.isVerticalBarLayout()) {
            i2 = countX;
            i3 = countY + 1;
            createSparseMatrix = FocusLogic.createSparseMatrix(cellLayout, layout, true, deviceProfile.hotseatAllAppsRank, !hotseat.hasIcons());
        } else if (i == 22 && deviceProfile.isVerticalBarLayout()) {
            i2 = countX + 1;
            i3 = countY;
            createSparseMatrix = FocusLogic.createSparseMatrix(cellLayout, layout, false, deviceProfile.hotseatAllAppsRank, !hotseat.hasIcons());
        } else {
            if (i == 67 || i == 112) {
                return shouldConsume;
            }
            i2 = countX;
            i3 = countY;
            createSparseMatrix = FocusLogic.createSparseMatrix(cellLayout);
        }
        int handleKeyEvent = FocusLogic.handleKeyEvent(i, i2, i3, createSparseMatrix, indexOfChild, indexOfChild2, childCount, Utilities.isRtl(view.getResources()));
        switch (handleKeyEvent) {
            case -10:
            case -2:
                int i4 = handleKeyEvent == -10 ? indexOfChild2 + 1 : indexOfChild2 - 1;
                int i5 = ((CellLayout.LayoutParams) view.getLayoutParams()).cellY;
                ShortcutAndWidgetContainer cellLayoutChildrenForIndex = getCellLayoutChildrenForIndex(workspace, i4);
                workspace.snapToPage(i4);
                if (cellLayoutChildrenForIndex != null) {
                    workspace.snapToPage(i4);
                    CellLayout cellLayout2 = (CellLayout) cellLayoutChildrenForIndex.getParent();
                    childAt = cellLayoutChildrenForIndex.getChildAt(FocusLogic.handleKeyEvent(i, i2 + 1, i3, FocusLogic.createSparseMatrix(cellLayout2, cellLayout2.getCountX(), i5), 100, i4, childCount, Utilities.isRtl(view.getResources())));
                    break;
                }
                childAt = null;
                break;
            case -9:
            case -5:
                int i6 = handleKeyEvent == -5 ? indexOfChild2 - 1 : indexOfChild2 + 1;
                workspace.snapToPage(i6);
                int i7 = ((CellLayout.LayoutParams) view.getLayoutParams()).cellY;
                ShortcutAndWidgetContainer cellLayoutChildrenForIndex2 = getCellLayoutChildrenForIndex(workspace, i6);
                if (cellLayoutChildrenForIndex2 != null) {
                    workspace.snapToPage(i6);
                    childAt = cellLayoutChildrenForIndex2.getChildAt(FocusLogic.handleKeyEvent(i, i2 + 1, i3, FocusLogic.createSparseMatrix((CellLayout) cellLayoutChildrenForIndex2.getParent(), -1, i7), 100, i6, childCount, Utilities.isRtl(view.getResources())));
                    break;
                }
                childAt = null;
                break;
            case -8:
                int i8 = indexOfChild2 + 1;
                childAt = getCellLayoutChildrenForIndex(workspace, i8).getChildAt(0);
                workspace.snapToPage(i8);
                break;
            case -7:
                childAt = shortcutAndWidgetContainer.getChildAt(shortcutAndWidgetContainer.getChildCount() - 1);
                break;
            case -6:
                childAt = shortcutAndWidgetContainer.getChildAt(0);
                break;
            case -4:
                int i9 = indexOfChild2 - 1;
                ShortcutAndWidgetContainer cellLayoutChildrenForIndex3 = getCellLayoutChildrenForIndex(workspace, i9);
                childAt = cellLayoutChildrenForIndex3.getChildAt(cellLayoutChildrenForIndex3.getChildCount() - 1);
                workspace.snapToPage(i9);
                break;
            case -3:
                int i10 = indexOfChild2 - 1;
                childAt = getCellLayoutChildrenForIndex(workspace, i10).getChildAt(0);
                workspace.snapToPage(i10);
                break;
            case -1:
                if (i == 19) {
                    childAt = viewGroup2;
                    break;
                }
                childAt = null;
                break;
            default:
                if (handleKeyEvent >= 0 && handleKeyEvent < shortcutAndWidgetContainer.getChildCount()) {
                    childAt = shortcutAndWidgetContainer.getChildAt(handleKeyEvent);
                    break;
                } else {
                    if (shortcutAndWidgetContainer.getChildCount() <= handleKeyEvent && handleKeyEvent < shortcutAndWidgetContainer.getChildCount() + shortcutsAndWidgets.getChildCount()) {
                        childAt = shortcutsAndWidgets.getChildAt(handleKeyEvent - shortcutAndWidgetContainer.getChildCount());
                        break;
                    }
                    childAt = null;
                    break;
                }
                break;
        }
        if (childAt != null) {
            childAt.requestFocus();
            playSoundEffect(i, view);
        }
        return shouldConsume;
    }

    static ShortcutAndWidgetContainer getCellLayoutChildrenForIndex(ViewGroup viewGroup, int i) {
        return ((CellLayout) viewGroup.getChildAt(i)).getShortcutsAndWidgets();
    }

    static void playSoundEffect(int i, View view) {
        switch (i) {
            case 19:
            case 92:
            case 122:
                view.playSoundEffect(2);
                break;
            case 20:
            case 93:
            case 123:
                view.playSoundEffect(4);
                break;
            case 21:
                view.playSoundEffect(1);
                break;
            case 22:
                view.playSoundEffect(3);
                break;
        }
    }
}
