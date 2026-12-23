package com.resourceful_refinement.content.buildable.layout;

import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableSize;

import java.util.List;
import java.util.Set;

/** Turns a size into the list of cells a buildable is made of. */
public interface BuildableLayout {
    /** Cells in local space, with the controller at the origin whatever the size. */
    List<BuildableCell> cells(BuildableSize size);

    /** The axes this layout responds to. */
    Set<BuildAxis> resizableAxes();

    static SectionedLayout.Builder along(BuildAxis axis) {
        return new SectionedLayout.Builder(axis);
    }
}
