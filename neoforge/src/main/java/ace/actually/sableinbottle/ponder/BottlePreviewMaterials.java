package ace.actually.sableinbottle.ponder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

public interface BottlePreviewMaterials {
    void sableinbottle$setMaterials(Map<BlockPos, BlockState> materials);
}
