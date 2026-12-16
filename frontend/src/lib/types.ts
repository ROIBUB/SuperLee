export type Permission =
  | 'EMPLOYEES_MANAGE' | 'SHIFTS_MANAGE' | 'PRODUCTS_VIEW' | 'PRODUCTS_MANAGE' | 'SHORTAGES_MANAGE' | 'STOCK_MANAGE'
  | 'SALES_MANAGE' | 'SALES_REPORTS' | 'SUPPLIERS_MANAGE' | 'ORDERS_MANAGE' | 'ORDERS_RECEIVE' | 'DELIVERIES_MANAGE';

export interface Account {
  username: string; fullName: string; branchId: number; branchCity: string; roles: string[]; permissions: Permission[]; demo: boolean;
}
export interface Session { accessToken: string; expiresInSeconds: number; user: Account }
export interface DemoAccount { key: string; label: string; description: string }
export interface Page<T> { items: T[]; page: number; size: number; total: number }

export interface Employee {
  username: string; fullName: string; branchId: number; branchCity: string; roles: string | null; licenses: string | null;
  hourlySalary: number; startContract: string; endContract: string; firedDate: string | null; status: string; bankAccount: string; demo: boolean;
}
export interface RoleRow { name: string; employees: number }
export interface Branch { id: number; city: string; shippingArea: number; phone: string; contactName: string; employees: number }

export interface Requirement { shiftId: number; role: string; required: number; assigned: number }
export interface Assignment {
  shiftId: number; username: string; fullName: string; role: string; available: boolean; drivesDelivery: boolean; startTime: string; endTime: string;
}
export interface Shift {
  shiftId: number; date: string; shiftType: string; startTime: string; endTime: string; closed: boolean;
  requirements: Requirement[]; employees: Assignment[];
}
export interface Week { branchId: number; weekStart: string; published: boolean; editable: boolean; availabilityOpen: boolean; shifts: Shift[] }
export interface Candidate {
  username: string; fullName: string; roles: string; licenses: string | null; available: boolean; assigned: boolean; weeklyShifts: number;
}
export interface MyShift {
  weekStart: string; shiftId: number; date: string; shiftType: string; role: string; startTime: string; endTime: string; canReportHours: boolean;
}
export interface Availability { weekStart: string; open: boolean; shifts: number[] }

export interface Product {
  id: number; name: string; manufacturer: string; category: string; subCategory: string; productType: string; categoryId: number;
  basePrice: number; currentPrice: number; minQuantity: number; inStore: number; inWarehouse: number; total: number; unitWeight: number; status: string;
}
export interface Discount {
  id: number; targetType: string; targetId: number; targetName: string; percent: number; startDate: string; endDate: string; status: string;
}
export interface ProductDetails {
  product: Product;
  batches: { location: 'STORE' | 'WAREHOUSE'; expiryDate: string; quantity: number }[];
  priceHistory: { startDate: string; price: number }[];
  offers: { supplierId: number; supplierName: string; price: number; discounts: string | null }[];
  discounts: Discount[];
}
export interface Category { id: number; name: string; type: string; parentId: number | null; products: number; lowStock: number }
export interface Shortage {
  id: number; name: string; manufacturer: string; total: number; minQuantity: number; missing: number; pendingOrderId: number | null; hasSupplier: boolean;
}
export interface Defect { id: number; productId: number; productName: string; defectType: string; description: string; defectDate: string }
export interface Sale { id: number; saleDate: string; units: number; revenue: number; cost: number }
export interface SaleDetails { sale: Sale; lines: OrderLine[] }
export interface ProductSales { productId: number; productName: string; units: number; revenue: number }

export interface Order {
  id: number; supplierId: number; supplierName: string; type: string; orderDate: string; supplyDate: string | null; receivedDate: string | null;
  deliveryId: number | null; weight: number | null; lineCount: number; units: number; totalPrice: number; stage: string;
}
export interface OrderLine { productId: number; productName: string; quantity: number; unitPrice: number }
export interface OrderDetails { order: Order; lines: OrderLine[] }
export interface PeriodicOrder {
  id: number; supplierId: number; supplierName: string; supplyDays: string; lastOrdered: string | null; editable: boolean;
  lineCount: number; units: number; totalPrice: number;
}
export interface PeriodicDetails { order: PeriodicOrder; lines: OrderLine[] }
export interface Supplier {
  id: number; name: string; hasDelivery: boolean; shipmentArea: number; supplyDays: string | null; products: number; openOrders: number;
}
export interface SupplierDetails {
  supplier: Supplier;
  catalog: { productId: number; productName: string; price: number }[];
  agreements: { productId: number; productName: string; minQuantity: number; discountPercent: number }[];
}

export interface Delivery {
  id: number; deliveryDate: string; shiftId: number | null; sourceBranchId: number; sourceCity: string; truck: string | null; driver: string | null;
  driverName: string | null; departureTime: string | null; arrivalTime: string | null; orderCount: number; arrivedCount: number;
  ordersWeight: number; truckCapacity: number | null; status: string;
}
export interface DeliveryOrder {
  branchId: number; branchCity: string; orderId: number; supplierId: number; supplierName: string; weight: number; shipmentArea: number; status: string;
}
export interface DeliveryDetails { delivery: Delivery; orders: DeliveryOrder[] }
export interface WaitingOrder {
  branchId: number; branchCity: string; orderId: number; supplierId: number; supplierName: string; shipmentArea: number; supplyDate: string;
  weight: number; type: string; overdue: boolean; possibleDates: string[];
}
export interface TruckOption {
  licensePlate: string; model: string; requiredLicense: string; capacity: number; bookedBy: number | null; matchingDrivers: number;
}
export interface DriverOption { username: string; fullName: string; licenses: string; booked: boolean }
export interface Truck {
  licensePlate: string; model: string; requiredLicense: string; truckWeight: number; maxWeight: number; capacity: number;
  openDeliveries: number; nextDelivery: string | null;
}
export interface Driver {
  username: string; fullName: string; branchId: number; branchCity: string; licenses: string | null; shiftsThisWeek: number;
  shiftsNextWeek: number; openDeliveries: number;
}

export interface Notification { id: number; type: string; title: string; message: string; link: string; createdAt: string; unread: boolean; branchCity: string | null }
export interface Dashboard {
  kpis: { activeEmployees: number | null; lowStockProducts: number | null; openPurchaseOrders: number | null; scheduledDeliveries: number | null };
  inventoryTrend: { date: string; received: number; sold: number }[] | null;
  deliveryStatus: { status: string; count: number }[] | null;
  upcomingShifts: {
    branchId: number; branchCity: string; weekStart: string; shiftId: number; date: string; shiftType: string; assigned: number; required: number;
  }[] | null;
  myShifts: MyShift[];
  recentActivity: { id: number; occurredAt: string; username: string; fullName: string; module: string; summary: string }[];
  pendingActions: Notification[];
  inventoryAlerts: Shortage[] | null;
}
