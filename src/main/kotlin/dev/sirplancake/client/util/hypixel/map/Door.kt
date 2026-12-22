package dev.sirplancake.client.util.hypixel.map;

class Door(val First: Int, val Second: Int) {
    var Type: DoorType? = null;
    var Opened: Boolean = false;
    var Scanned: Boolean = false;
    var OnMap: Boolean = false;
    var Merged: Boolean = false;

    fun Sideways(): Boolean {
        return Second - First == 1;
    }

    fun IsKey(): Boolean {
        return Type == DoorType.WITHER || Type == DoorType.BLOOD;
    }
}
