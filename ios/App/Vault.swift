import Foundation
import CryptoKit
import CommonCrypto

enum Vault {
    static let magic = Data("SHFTIOS1".utf8)
    static let android = Data("SHFTBK02".utf8)
    static func key(_ password:String,_ salt:Data) throws -> SymmetricKey {
        guard password.count >= 12, password.utf8.count <= 1024, salt.count == 16 else { throw Fault.invalid }
        var buffer = [UInt8](repeating:0,count:32)
        let result = password.withCString { ptr in
            salt.withUnsafeBytes { bytes in
                CCKeyDerivationPBKDF(CCPBKDFAlgorithm(kCCPBKDF2),ptr,password.utf8.count,
                    bytes.bindMemory(to:UInt8.self).baseAddress,16,CCPseudoRandomAlgorithm(kCCPRFHmacAlgSHA256),310000,&buffer,32)
            }
        }
        guard result == kCCSuccess else { throw Fault.invalid }
        return SymmetricKey(data:buffer)
    }
    static func seal(_ plain:Data,password:String) throws -> Data {
        guard plain.count <= 32*1024*1024-52 else { throw Fault.invalid }
        let salt = SymmetricKey(size:.bits128).withUnsafeBytes { Data($0) }
        let box = try AES.GCM.seal(plain,using:key(password,salt),authenticating:magic)
        guard let data = box.combined else { throw Fault.invalid }
        return magic + salt + data
    }
    static func open(_ bytes:Data,password:String) throws -> Book {
        let header = Data(bytes.prefix(8))
        guard bytes.count >= 53, header == magic || header == android else { throw Fault.invalid }
        let box = try AES.GCM.SealedBox(combined:bytes.dropFirst(24))
        let plain = try AES.GCM.open(box,using:key(password,bytes.subdata(in:8..<24)),authenticating:header)
        if header == android {
            let imported = try AndroidExport.decode(plain)
            return Book(jobs:imported.jobs,shifts:imported.shifts,salaries:imported.salaries,androidHistory:imported.history)
        }
        return try JSONDecoder().decode(Book.self,from:plain)
    }
}
