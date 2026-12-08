package fr.eriniumgroup;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/** Point d'entrée du mod. La logique vit dans les packages {@code rank}, {@code permission}, etc. */
@Mod(Erinium_rank_renewed.MODID)
public class Erinium_rank_renewed {

    public static final String MODID = "erinium_rank_renewed";
    private static final Logger LOGGER = LogUtils.getLogger();

    public Erinium_rank_renewed() {
        fr.eriniumgroup.network.RankNetwork.register();
        LOGGER.info("Erinium Rank Renewed chargé");
    }
}
