package DomainLayer.inventoryDomain.orders;

public enum SupplyOrderStatus {
    Open, //it's possible to edit
    Close,//isn't possible to edit
    Ordered, //The InventoryManger Ordered the order
    Received, // warehouse employee / InventoryManger update that the order arrived .
}

