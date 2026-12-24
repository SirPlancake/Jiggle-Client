package dev.sirplancake.client.update;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.version.VersionComparisonOperator;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;

object Requirements {
    private const val DEPENDS: String = "depends";
    private const val JAVA_ID: String = "java";
    private const val JAVA_NAME: String = "Java";
    private val MINIMUMS: Set<VersionComparisonOperator> = setOf(VersionComparisonOperator.GREATER_EQUAL, VersionComparisonOperator.GREATER);

    fun Missing(Metadata: JsonObject): List<String> {
        val Depends: JsonObject = Metadata.getAsJsonObject(DEPENDS) ?: return emptyList();
        return Depends.entrySet().mapNotNull {
            Entry: Map.Entry<String, JsonElement> -> MissingMod(Entry.key, Rules(Entry.value));
        };
    }

    private fun MissingMod(ID: String, Rules: Collection<VersionPredicate>): String? {
        val Installed: ModMetadata? = FabricLoader.getInstance().getModContainer(ID).orElse(null)?.metadata;
        val Fits: Boolean = Installed != null && Rules.any {
            Rule: VersionPredicate -> Rule.test(Installed.version);
        };
        if (Fits) return null;
        val Name: String = if (ID == JAVA_ID) JAVA_NAME else Installed?.name ?: ID;
        val Lowest: Version = Minimum(Rules) ?: return (Name + " " + Rules.joinToString(" or ")).removeSuffix(" *");
        return Name + " " + Lowest.friendlyString.substringBefore("+") + " or newer";
    }

    private fun Minimum(Rules: Collection<VersionPredicate>): Version? {
        return Rules.flatMap(VersionPredicate::getTerms).firstOrNull {
            Term: VersionPredicate.PredicateTerm -> Term.operator in MINIMUMS;
        }?.referenceVersion;
    }

    private fun Rules(Value: JsonElement): Collection<VersionPredicate> {
        if (!Value.isJsonArray) return listOf(VersionPredicate.parse(Value.asString));
        return VersionPredicate.parse(Value.asJsonArray.map(JsonElement::getAsString));
    }
}