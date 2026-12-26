package ace.actually.sableinbottle.mixin;

import ace.actually.sableinbottle.ponder.BottlePreviewMaterials;
import com.simibubi.create.content.decoration.copycat.CopycatModel;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.render.VirtualRenderHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.Map;

@Mixin(value = PonderLevel.class, remap = false)
abstract class BottlePonderLevelMixin extends SchematicLevel implements BottlePreviewMaterials {
    @Unique private Map<BlockPos, BlockState> sableinbottle$materials;

    @Override
    public void sableinbottle$setMaterials(Map<BlockPos, BlockState> materials) {
        sableinbottle$materials = materials;
    }

    protected BottlePonderLevelMixin(Level original) {
        super(original);
    }

    // Catnip asks the level for model data before baking each section. Virtual
    // blocks are absent from the real client's chunk model data manager.
    @Override
    public ModelData getModelData(BlockPos pos) {
        var entity = blockEntities.get(pos);
        BlockState fill = sableinbottle$materials == null ? null : sableinbottle$materials.get(pos);
        boolean restored = entity != null && entity.getPersistentData().getBoolean("sableinbottle.preview");
        if (restored || (fill != null && !getBlockState(pos).isAir())) {
            var builder = restored ? entity.getModelData().derive() : ModelData.builder();
            if (fill != null) builder.with(CopycatModel.MATERIAL_PROPERTY, fill);
            return builder.with(VirtualRenderHelper.VIRTUAL_PROPERTY, true).build();
        }
        return super.getModelData(pos);
    }
}
