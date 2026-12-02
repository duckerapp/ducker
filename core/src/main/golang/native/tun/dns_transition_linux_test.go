// The pinned gVisor installs transport handlers after its packet reader starts.
// Its startup order races under this whole-stack test even on the baseline.
//go:build with_gvisor && !race

package tun

import (
	"bytes"
	"errors"
	"net/netip"
	"os"
	"testing"
	"time"

	"github.com/metacubex/gvisor/pkg/tcpip"
	"github.com/metacubex/gvisor/pkg/tcpip/checksum"
	"github.com/metacubex/gvisor/pkg/tcpip/header"
	"github.com/metacubex/mihomo/component/fakeip"
	"github.com/metacubex/mihomo/component/resolver"
	C "github.com/metacubex/mihomo/constant"
	"github.com/metacubex/mihomo/dns"
	D "github.com/miekg/dns"
	"golang.org/x/sys/unix"
)

func TestTunRejectsStaleFakeIPOnWire(t *testing.T) {
	oldMapper := resolver.DefaultHostMapper.Load()
	t.Cleanup(func() { resolver.DefaultHostMapper.Store(oldMapper) })
	ipv4, err := fakeip.New(fakeip.Options{IPNet: netip.MustParsePrefix("198.18.221.1/24"), Size: 16})
	if err != nil {
		t.Fatal(err)
	}
	ipv6, err := fakeip.New(fakeip.Options{IPNet: netip.MustParsePrefix("fd00:221::1/64"), Size: 16})
	if err != nil {
		t.Fatal(err)
	}
	resolver.DefaultHostMapper.Store(dns.NewEnhancer(dns.EnhancerConfig{
		IPv6: true, EnhancedMode: C.DNSFakeIP, FakeIPPool: ipv4, FakeIPPool6: ipv6,
	}))
	destinations := []netip.Addr{ipv4.Lookup("fixture.test"), ipv6.Lookup("fixture.test")}
	for _, destination := range destinations {
		resolver.RecordFakeIP(destination)
		if resolver.IsStaleFakeIP(destination) {
			t.Fatalf("fresh allocation %s rejected", destination)
		}
	}
	resolver.DefaultHostMapper.Store(nil)

	for _, stack := range []string{"system", "mixed", "gvisor", "mips"} {
		t.Run(stack, func(t *testing.T) {
			client := openTestTun(t, stack, "127.0.0.42/24,::1/126", "")

			for _, destination := range destinations {
				source := netip.MustParseAddr("192.0.2.42")
				if destination.Is6() {
					source = netip.MustParseAddr("2001:db8:221::42")
				}
				for _, isTCP := range []bool{true, false} {
					port := uint16(38002)
					if isTCP {
						port = 38001
					}
					request := probePacket(source, destination, isTCP, port, make([]byte, 800))
					if err := client.SetDeadline(time.Now().Add(time.Second)); err != nil {
						t.Fatal(err)
					}
					if _, err := client.Write(request); err != nil {
						t.Fatal(err)
					}
					reply := make([]byte, 4096)
					n, err := client.Read(reply)
					if err != nil {
						t.Fatalf("TCP=%t destination=%s: %v", isTCP, destination, err)
					}
					checkRejection(t, reply[:n], request, isTCP)
				}
			}
		})
	}
}

func TestTunDisablesPortalHijack(t *testing.T) {
	old := resolver.DefaultService
	t.Cleanup(func() { resolver.DefaultService = old })
	pool, err := fakeip.New(fakeip.Options{IPNet: netip.MustParsePrefix("198.18.223.1/24"), Size: 16})
	if err != nil {
		t.Fatal(err)
	}
	// A resolver can still exist while Android is attaching the new interface.
	resolver.DefaultService = dns.NewService(nil, dns.NewEnhancer(dns.EnhancerConfig{
		EnhancedMode: C.DNSFakeIP, FakeIPPool: pool, FakeIPSkipper: &fakeip.Skipper{},
	}))
	msg := new(D.Msg)
	msg.SetQuestion("portal-check.test.", D.TypeA)
	query, err := msg.Pack()
	if err != nil {
		t.Fatal(err)
	}
	for _, mode := range []struct {
		name string
		dns  string
		want bool
	}{
		{name: "enabled", dns: "192.0.2.250", want: true},
		{name: "disabled"},
	} {
		t.Run(mode.name, func(t *testing.T) {
			client := openTestTun(t, "gvisor", "192.0.2.1/24,2001:db8:221::1/64", mode.dns)
			for _, destination := range []netip.Addr{
				netip.MustParseAddr("192.0.2.2"),
				netip.MustParseAddr("2001:db8:221::2"),
			} {
				source := netip.MustParseAddr("192.0.2.1")
				if destination.Is6() {
					source = netip.MustParseAddr("2001:db8:221::1")
				}
				packet := probePacket(source, destination, false, 53, query)
				if err := client.SetDeadline(time.Now().Add(400 * time.Millisecond)); err != nil {
					t.Fatal(err)
				}
				if _, err := client.Write(packet); err != nil {
					t.Fatal(err)
				}
				response := make([]byte, 4096)
				n, err := client.Read(response)
				if !mode.want {
					if !errors.Is(err, os.ErrDeadlineExceeded) {
						t.Fatalf("disabled portal %s returned %d bytes, error %v", destination, n, err)
					}
					continue
				}
				if err != nil {
					t.Fatalf("enabled portal %s: %v", destination, err)
				}
				var ip header.Network = header.IPv4(response[:n])
				if destination.Is6() {
					ip = header.IPv6(response[:n])
				}
				answer := new(D.Msg)
				if err := answer.Unpack(header.UDP(ip.Payload()).Payload()); err != nil || len(answer.Answer) != 1 {
					t.Fatalf("invalid DNS reply from %s: %v", destination, err)
				}
			}
		})
	}
}

func openTestTun(t *testing.T, stack, gateway, dns string) *os.File {
	t.Helper()
	device, err := unix.Socketpair(unix.AF_UNIX, unix.SOCK_DGRAM|unix.SOCK_CLOEXEC|unix.SOCK_NONBLOCK, 0)
	if err != nil {
		t.Fatal(err)
	}
	client := os.NewFile(uintptr(device[1]), "tun-test-client")
	t.Cleanup(func() { _ = client.Close() })
	listener, err := Start(device[0], stack, "", gateway, "", dns)
	if err != nil {
		t.Fatal(err)
	}
	t.Cleanup(func() { _ = listener.Close() })
	return client
}

func probePacket(source, destination netip.Addr, isTCP bool, port uint16, datagram []byte) []byte {
	protocol := header.UDPProtocolNumber
	payload := make([]byte, header.UDPMinimumSize+len(datagram))
	if isTCP {
		protocol = header.TCPProtocolNumber
		payload = make([]byte, header.TCPMinimumSize)
	}
	src := tcpip.AddrFromSlice(source.AsSlice())
	dst := tcpip.AddrFromSlice(destination.AsSlice())
	pseudo := header.PseudoHeaderChecksum(protocol, src, dst, uint16(len(payload)))
	if isTCP {
		tcp := header.TCP(payload)
		tcp.Encode(&header.TCPFields{SrcPort: 37001, DstPort: port, SeqNum: 42,
			DataOffset: header.TCPMinimumSize, Flags: header.TCPFlagSyn, WindowSize: 1024})
		tcp.SetChecksum(^checksum.Checksum(payload, pseudo))
	} else {
		udp := header.UDP(payload)
		udp.Encode(&header.UDPFields{SrcPort: 37002, DstPort: port, Length: uint16(len(payload))})
		copy(udp.Payload(), datagram)
		udp.SetChecksum(^checksum.Checksum(payload, pseudo))
	}
	if source.Is6() {
		packet := make([]byte, header.IPv6FixedHeaderSize)
		header.IPv6(packet).Encode(&header.IPv6Fields{SrcAddr: src, DstAddr: dst,
			PayloadLength: uint16(len(payload)), TransportProtocol: protocol, HopLimit: 64})
		return append(packet, payload...)
	}
	packet := make([]byte, header.IPv4MinimumSize)
	ip := header.IPv4(packet)
	ip.Encode(&header.IPv4Fields{SrcAddr: src, DstAddr: dst,
		TotalLength: uint16(len(packet) + len(payload)), Protocol: uint8(protocol), TTL: 64})
	ip.SetChecksum(^ip.CalculateChecksum())
	return append(packet, payload...)
}

func checkRejection(t *testing.T, reply, request []byte, isTCP bool) {
	t.Helper()
	var response, original header.Network
	if header.IPVersion(request) == 4 {
		response, original = header.IPv4(reply), header.IPv4(request)
	} else {
		response, original = header.IPv6(reply), header.IPv6(request)
	}
	if response.SourceAddress() != original.DestinationAddress() || response.DestinationAddress() != original.SourceAddress() {
		t.Fatalf("unexpected response %x", reply)
	}
	payload := response.Payload()
	if isTCP {
		tcp := header.TCP(payload)
		if response.TransportProtocol() != header.TCPProtocolNumber ||
			tcp.Flags()&(header.TCPFlagRst|header.TCPFlagAck) != header.TCPFlagRst|header.TCPFlagAck ||
			tcp.AckNumber() != 43 || tcp.SourcePort() != 38001 || tcp.DestinationPort() != 37001 {
			t.Fatalf("invalid TCP reset %x", reply)
		}
		return
	}
	var quoted []byte
	if header.IPVersion(request) == 4 {
		icmp := header.ICMPv4(payload)
		if response.TransportProtocol() != header.ICMPv4ProtocolNumber || icmp.Type() != header.ICMPv4DstUnreachable ||
			icmp.Code() != header.ICMPv4PortUnreachable || checksum.Checksum(payload, 0) != 0xffff {
			t.Fatalf("invalid ICMPv4 rejection %x", reply)
		}
		quoted = icmp.Payload()
	} else {
		icmp := header.ICMPv6(payload)
		if response.TransportProtocol() != header.ICMPv6ProtocolNumber || icmp.Type() != header.ICMPv6DstUnreachable ||
			icmp.Code() != header.ICMPv6PortUnreachable ||
			checksum.Checksum(payload, header.PseudoHeaderChecksum(header.ICMPv6ProtocolNumber,
				response.SourceAddress(), response.DestinationAddress(), uint16(len(payload)))) != 0xffff {
			t.Fatalf("invalid ICMPv6 rejection %x", reply)
		}
		quoted = payload[header.ICMPv6DstUnreachableMinimumSize:]
	}
	if len(quoted) < len(request)-len(original.Payload())+header.UDPMinimumSize || !bytes.Equal(quoted, request[:len(quoted)]) {
		t.Fatalf("rejection did not quote the original UDP header: %x", quoted)
	}
}
