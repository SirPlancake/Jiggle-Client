package dev.sirplancake.client.util.hypixel.map;

enum class RoomType(val MapColor: Int, val Color: Int) {
    NORMAL(63, 0xFF7C5A3A.toInt()),
    RARE(63, 0xFF7C5A3A.toInt()),
    ENTRANCE(30, 0xFF16A34A.toInt()),
    BLOOD(18, 0xFFDC2626.toInt()),
    FAIRY(82, 0xFFEC4899.toInt()),
    CHAMPION(74, 0xFFEAB308.toInt()),
    PUZZLE(66, 0xFF9333EA.toInt()),
    TRAP(62, 0xFFEA7A16.toInt()),
    UNKNOWN(85, 0xFF52525B.toInt());

    companion object {
        fun FromMap(Color: Int): RoomType? {
            return entries.firstOrNull {
                Type: RoomType -> Type.MapColor == Color;
            };
        }
    }
}
