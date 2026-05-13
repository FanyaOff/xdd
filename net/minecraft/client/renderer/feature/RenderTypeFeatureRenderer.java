package net.minecraft.client.renderer.feature;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;

public abstract class RenderTypeFeatureRenderer<Submit extends SubmitNode> implements FeatureRenderer<Submit> {
  private Group currentGroup;
  
  private final List<Group> groups = new ArrayList<>();
  
  protected abstract void buildGroup(FeatureFrameContext paramFeatureFrameContext, List<Submit> paramList);
  
  protected final VertexConsumer getVertexBuilder(RenderType renderType) {
    return currentGroup().getVertexBuilder(renderType);
  }
  
  private Group currentGroup() {
    return Objects.<Group>requireNonNull(this.currentGroup, "Not preparing group");
  }
  
  public final void prepareGroup(FeatureFrameContext context, List<Submit> submits, boolean strictlyOrdered) {
    this.currentGroup = new Group(context.stagedVertexBuffer(), !strictlyOrdered);
    buildGroup(context, submits);
    this.groups.add(this.currentGroup);
    this.currentGroup = null;
  }
  
  public void executeGroup(FeatureFrameContext context, int groupIndex, List<Submit> submits, boolean strictlyOrdered) {
    Group group = this.groups.get(groupIndex);
    for (int i = 0; i < group.draws.size(); i++) {
      PreparedRenderType renderType = group.drawRenderTypes.get(i);
      StagedVertexBuffer.ExecuteInfo info = context.stagedVertexBuffer().getExecuteInfo(group.draws.get(i));
      if (info != null)
        renderType.drawFromBuffer(info); 
    } 
  }
  
  public void finishExecute(FeatureFrameContext context) {
    this.groups.clear();
  }
  
  private static class Group {
    private final StagedVertexBuffer stagedBuffer;
    
    private final boolean canReorder;
    
    private final List<StagedVertexBuffer.Draw> draws = new ArrayList<>();
    
    private final List<PreparedRenderType> drawRenderTypes = new ArrayList<>();
    
    private RenderType lastRenderType;
    
    private StagedVertexBuffer.Draw lastDraw;
    
    private Group(StagedVertexBuffer stagedBuffer, boolean canReorder) {
      this.stagedBuffer = stagedBuffer;
      this.canReorder = canReorder;
    }
    
    public VertexConsumer getVertexBuilder(RenderType renderType) {
      if (this.lastDraw == null || this.lastRenderType != renderType || !renderType.canConsolidateConsecutiveGeometry()) {
        this.lastDraw = getOrAddDraw(renderType);
        this.lastRenderType = renderType;
      } 
      return this.stagedBuffer.getVertexBuilder(this.lastDraw);
    }
    
    private StagedVertexBuffer.Draw getOrAddDraw(RenderType renderType) {
      PreparedRenderType preparedRenderType = renderType.prepare();
      int existingIndex = (this.canReorder && renderType.canConsolidateConsecutiveGeometry()) ? this.drawRenderTypes.indexOf(preparedRenderType) : -1;
      if (existingIndex != -1)
        return this.draws.get(existingIndex); 
      VertexSorting quadSorting = renderType.sortOnUpload() ? RenderSystem.getProjectionType().vertexSorting() : null;
      StagedVertexBuffer.Draw draw = this.stagedBuffer.appendDraw(renderType.format(), renderType.primitiveTopology(), quadSorting);
      this.draws.add(draw);
      this.drawRenderTypes.add(preparedRenderType);
      return draw;
    }
  }
}
