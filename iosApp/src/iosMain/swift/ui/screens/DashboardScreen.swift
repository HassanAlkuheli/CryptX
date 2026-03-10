import SwiftUI
import CryptXShared

struct DashboardScreen: View {
    @EnvironmentObject var walletVM: WalletViewModelWrapper
    let onProfileClick: () -> Void
    let onSendClick: () -> Void
    let onReceiveClick: () -> Void
    let onSettingsClick: () -> Void

    @State private var sortHighestFirst = true

    var body: some View {
        ScrollView {
            VStack(spacing: 0) {
                DashboardHeader(
                    userName: "Alex",
                    onSettingsClick: onSettingsClick
                )

                let totalBalance = walletVM.state.holdings.reduce(0.0) { acc, h in
                    acc + (Double(h.eqToUsdt) ?? 0)
                }

                BalanceCard(
                    balance: totalBalance > 0 ? totalBalance : 87430.12,
                    percentageChange: 10.2,
                    onTransactionClick: onSendClick
                )
                .padding(.horizontal, 20)

                // Send / Receive shortcuts
                HStack(spacing: 16) {
                    ActionButton(icon: "paperplane.fill", label: "Send", action: onSendClick)
                    ActionButton(icon: "qrcode", label: "Receive", action: onReceiveClick)
                    ActionButton(icon: "person.fill", label: "Profile", action: onProfileClick)
                }
                .padding(.horizontal, 20)
                .padding(.top, 20)

                Spacer().frame(height: 24)

                // Holdings Header
                HStack {
                    Text("Holdings")
                        .font(.system(size: 18, weight: .bold))
                        .foregroundColor(Theme.onBackground)

                    Spacer()

                    Button(action: { sortHighestFirst.toggle() }) {
                        HStack(spacing: 4) {
                            Image(systemName: sortHighestFirst ? "chevron.down" : "chevron.up")
                                .font(.system(size: 12))
                            Text(sortHighestFirst ? "Highest" : "Lowest")
                                .font(.system(size: 12))
                        }
                        .foregroundColor(Theme.primary)
                    }
                }
                .padding(.horizontal, 20)
                .padding(.bottom, 16)

                let assets = walletVM.state.holdings.map { holding in
                    AssetItemData(
                        symbol: holding.symbol,
                        name: holding.name,
                        quantity: Double(holding.amount) ?? 0,
                        value: Double(holding.eqToUsdt) ?? 0,
                        change: getChange(symbol: holding.symbol)
                    )
                }

                let displayAssets = assets.isEmpty ? [
                    AssetItemData(symbol: "ETH", name: "Ethereum", quantity: 50.0, value: 503.12, change: 8.2),
                    AssetItemData(symbol: "BTC", name: "Bitcoin", quantity: 2.05, value: 26927.0, change: -2.1),
                    AssetItemData(symbol: "LTC", name: "Litecoin", quantity: 2.05, value: 6927.0, change: 5.3),
                    AssetItemData(symbol: "XRP", name: "Ripple", quantity: 2.05, value: 4637.0, change: -1.5)
                ] : assets

                let sortedAssets = sortHighestFirst
                    ? displayAssets.sorted { $0.value > $1.value }
                    : displayAssets.sorted { $0.value < $1.value }

                LazyVStack(spacing: 6) {
                    ForEach(sortedAssets) { asset in
                        AssetItem(asset: asset)
                            .padding(.horizontal, 20)
                    }
                }
                .padding(.bottom, 100)
            }
        }
        .refreshable {
            walletVM.refresh()
        }
        .onAppear {
            walletVM.loadWallet()
        }
    }

    func getChange(symbol: String) -> Double {
        switch symbol {
        case "ETH": return 8.2
        case "BTC": return -2.1
        case "LTC": return 5.3
        case "XRP": return -1.5
        default: return 0.0
        }
    }
}

// MARK: - ActionButton

struct ActionButton: View {
    let icon: String
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: 8) {
                Image(systemName: icon)
                    .font(.system(size: 20))
                    .foregroundColor(Theme.primary)
                    .frame(width: 48, height: 48)
                    .background(Theme.surfaceCard)
                    .clipShape(Circle())

                Text(label)
                    .font(.system(size: 12, weight: .medium))
                    .foregroundColor(Theme.textSecondary)
            }
            .frame(maxWidth: .infinity)
        }
    }
}
