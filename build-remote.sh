JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64 mvn clean package
scp ./plugin/target/BedwarsRel-*.jar reiluc17@192.168.1.13:/home/reiluc17/Documents/docker/MinecraftTestingServer/BedwarsData/plugins/BedwarsRel.jar
# ssh -t reiluc17@192.168.1.13 docker restart minecrafttestingserver-bedwars-1
# ssh -t reiluc17@192.168.1.13 docker logs minecrafttestingserver-bedwars-1 -f --tail 10