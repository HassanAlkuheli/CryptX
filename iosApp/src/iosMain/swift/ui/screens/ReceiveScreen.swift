import SwiftUI
import CoreImage.CIFilterBuiltins
import CryptXShared

struct ReceiveScreen: View {
    @EnvironmentObject var receiveVM: ReceiveViewModel
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            ScreenHeader(title: "Receive", onBackClick: onBack)

            ScrollView {
                VStack(spacing: 24) {
                    // Chain picker
                    ChainPicker(
                        selected: receiveVM.state.selectedChain,
                        onSelect: { receiveVM.selectChain($0) }
                    )
                    .padding(.horizontal, 20)

                    if receiveVM.state.isLoading {
                        ProgressView()
                            .progressViewStyle(CircularProgressViewStyle(tint: Theme.primary))
                            .frame(height: 200)
                    } else if let info = receiveVM.state.addressInfo {
                        // QR Code
                        VStack(spacing: 16) {
                            if let qrImage = generateQRCode(from: info.qrContent) {
                                Image(uiImage: qrImage)
                                    .interpolation(.none)
                                    .resizable()
                                    .scaledToFit()
                                    .frame(width: 220, height: 220)
                                    .padding(16)
                                    .background(Color.white)
                                    .cornerRadius(16)
                            }

                            Text(info.chain.chainName)
                                .font(.system(size: 16, weight: .bold))
                                .foregroundColor(Theme.onBackground)

                            // Address display
                            VStack(spacing: 8) {
                                Text("Your Address")
                                    .font(.system(size: 12))
                                    .foregroundColor(Theme.textSecondary)

                                Text(info.address)
                                    .font(.system(size: 13, weight: .medium, design: .monospaced))
                                    .foregroundColor(Theme.onBackground)
                                    .multilineTextAlignment(.center)
                                    .lineLimit(3)
                                    .padding(.horizontal, 20)
                            }
                            .padding(16)
                            .frame(maxWidth: .infinity)
                            .background(Theme.surfaceCard)
                            .cornerRadius(12)

                            // Copy / Share buttons
                            HStack(spacing: 16) {
                                Button(action: {
                                    UIPasteboard.general.string = info.address
                                }) {
                                    HStack(spacing: 8) {
                                        Image(systemName: "doc.on.doc")
                                        Text("Copy")
                                    }
                                    .font(.system(size: 14, weight: .medium))
                                    .foregroundColor(Theme.primary)
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 44)
                                    .background(Theme.surfaceCard)
                                    .cornerRadius(10)
                                }

                                ShareLink(item: info.address) {
                                    HStack(spacing: 8) {
                                        Image(systemName: "square.and.arrow.up")
                                        Text("Share")
                                    }
                                    .font(.system(size: 14, weight: .medium))
                                    .foregroundColor(Theme.primary)
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 44)
                                    .background(Theme.surfaceCard)
                                    .cornerRadius(10)
                                }
                            }

                            // Derivation path info
                            HStack(spacing: 6) {
                                Image(systemName: "info.circle")
                                    .foregroundColor(Theme.textMuted)
                                    .font(.system(size: 12))
                                Text("Path: \(info.derivationPath)")
                                    .font(.system(size: 11, design: .monospaced))
                                    .foregroundColor(Theme.textMuted)
                            }
                        }
                        .padding(.horizontal, 20)
                    } else if let error = receiveVM.state.error {
                        VStack(spacing: 12) {
                            Image(systemName: "exclamationmark.triangle")
                                .font(.system(size: 40))
                                .foregroundColor(Theme.error)
                            Text(error)
                                .font(.system(size: 14))
                                .foregroundColor(Theme.textSecondary)
                                .multilineTextAlignment(.center)
                        }
                        .padding(40)
                    }
                }
                .padding(.bottom, 40)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .onAppear {
            receiveVM.loadAddress(chain: receiveVM.state.selectedChain)
        }
    }

    // MARK: - QR Code Generator

    private func generateQRCode(from string: String) -> UIImage? {
        let context = CIContext()
        let filter = CIFilter.qrCodeGenerator()
        filter.message = Data(string.utf8)
        filter.correctionLevel = "M"

        guard let outputImage = filter.outputImage else { return nil }

        let scale = 220.0 / outputImage.extent.size.width
        let scaledImage = outputImage.transformed(by: CGAffineTransform(scaleX: scale, y: scale))

        guard let cgImage = context.createCGImage(scaledImage, from: scaledImage.extent) else {
            return nil
        }
        return UIImage(cgImage: cgImage)
    }
}
