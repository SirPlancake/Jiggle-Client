package dev.sirplancake.client.profile;

class StorageSheet(val Name: String, val Columns: Int, val Slots: List<WorthItem?>, val Side: Int = 0);

class Storage(val Name: String, val Sheets: List<StorageSheet>);